"""Train random weights, resume checkpoint, validate, export Android ONNX."""
import argparse,json,random,os
from pathlib import Path
import torch
import torch.nn.functional as F
from model import TorkLM,LastToken,CONTEXT,PAD,BOS,EOS

def records(path):
    text=Path(path).read_text(encoding="utf8")
    if path.endswith(".jsonl"):
        for line in text.splitlines():
            if line.strip():
                r=json.loads(line)
                yield r["question"],r["answer"]
    else:
        lines=text.splitlines()
        pairs=[]
        for i in range(len(lines)-1):
            if lines[i].startswith("soru: ") and lines[i+1].startswith("cevap: "):
                pairs.append((lines[i][6:],lines[i+1][7:]))
        if pairs:yield from pairs
        else:
            for i in range(0,len(text),160):yield "",text[i:i+160]

def encoded(q,a):
    prefix=[BOS]+list(("Kullanıcı: "+q+"\nTork AI: ").encode("utf8")) if q else [BOS]
    answer=list(a.encode("utf8"))+[EOS]
    ids=(prefix+answer)[-CONTEXT-1:]
    if len(ids)<2:return None
    mask=([False]*len(prefix)+[True]*len(answer))[-CONTEXT-1:]
    x=ids[:-1];y=[v if m else -100 for v,m in zip(ids[1:],mask[1:])]
    return [PAD]*(CONTEXT-len(x))+x,[-100]*(CONTEXT-len(y))+y

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--data",nargs="+",required=True);p.add_argument("--out",default="trained")
    p.add_argument("--steps",type=int,default=2000);p.add_argument("--batch",type=int,default=8)
    p.add_argument("--d",type=int,default=192);p.add_argument("--layers",type=int,default=6);p.add_argument("--heads",type=int,default=6)
    p.add_argument("--device",default="cuda" if torch.cuda.is_available() else "cpu");p.add_argument("--resume",action="store_true")
    p.add_argument("--export",action="store_true");p.add_argument("--seed",type=int,default=2026)
    a=p.parse_args();torch.manual_seed(a.seed);torch.set_num_threads(min(8,os.cpu_count() or 1));rng=random.Random(a.seed)
    pairs=list(dict.fromkeys(pair for path in a.data for pair in records(path)));rng.shuffle(pairs);split=max(1,len(pairs)//10)
    val=[e for q,v in pairs[:split] if (e:=encoded(q,v))];train=[e for q,v in pairs[split:] if (e:=encoded(q,v))]
    if not train or not val:raise ValueError("Need at least two distinct examples")
    out=Path(a.out);out.mkdir(parents=True,exist_ok=True);checkpoint=out/"checkpoint.pt"
    m=TorkLM(a.d,a.layers,a.heads).to(a.device);opt=torch.optim.AdamW(m.parameters(),lr=3e-4);start=0
    if a.resume and checkpoint.exists():
        state=torch.load(checkpoint,map_location=a.device,weights_only=True)
        if state["config"]!=m.config:raise ValueError("Architecture mismatch")
        m.load_state_dict(state["model"]);opt.load_state_dict(state["optimizer"]);start=state["step"]
    def batch(rows):return tuple(torch.tensor(v,dtype=torch.long,device=a.device) for v in zip(*rows))
    def evaluate():
        m.eval()
        with torch.no_grad():
            losses=[]
            for i in range(0,min(len(val),256),a.batch):
                x,y=batch(val[i:i+a.batch]);losses.append(F.cross_entropy(m(x).reshape(-1,259),y.flatten(),ignore_index=-100).item())
        m.train();return sum(losses)/len(losses)
    best=evaluate();print("parameters",sum(x.numel() for x in m.parameters()),"validation",best,flush=True)
    best_weights={k:v.detach().cpu().clone() for k,v in m.state_dict().items()}
    for step in range(start,start+a.steps):
        x,y=batch([rng.choice(train) for _ in range(a.batch)]);opt.zero_grad(set_to_none=True)
        loss=F.cross_entropy(m(x).reshape(-1,259),y.flatten(),ignore_index=-100)
        if not torch.isfinite(loss):raise RuntimeError("nonfinite loss")
        loss.backward();torch.nn.utils.clip_grad_norm_(m.parameters(),1.0);opt.step()
        if (step+1)%100==0 or step+1==start+a.steps:
            v=evaluate();print("step",step+1,"train",float(loss.detach()),"validation",v,flush=True)
            if v<best:best=v;best_weights={k:x.detach().cpu().clone() for k,x in m.state_dict().items()}
            tmp=checkpoint.with_suffix(".tmp");torch.save({"config":m.config,"model":m.state_dict(),"optimizer":opt.state_dict(),"step":step+1},tmp);tmp.replace(checkpoint)
    m.load_state_dict(best_weights)
    if a.export:
        import onnx,onnxruntime as ort,numpy as np
        m.cpu().eval();sample=torch.tensor([[PAD]*(CONTEXT-1)+[BOS]],dtype=torch.long)
        target=out/"tork-text.onnx"
        torch.onnx.export(LastToken(m),sample,str(target),input_names=["input_ids"],output_names=["logits"],opset_version=17,dynamo=False)
        onnx.checker.check_model(str(target));session=ort.InferenceSession(str(target),providers=["CPUExecutionProvider"])
        actual=session.run(None,{"input_ids":sample.numpy()})[0]
        with torch.no_grad():expected=LastToken(m)(sample).numpy()
        np.testing.assert_allclose(actual,expected,atol=2e-4,rtol=2e-4)
        print("ONNX verified",target,flush=True)
if __name__=="__main__":main()
