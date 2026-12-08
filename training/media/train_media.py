"""Original caption-conditioned image diffusion and point-cloud VAE experiments.
Use only images and point clouds whose training rights you have.
JSONL: {"caption":"...", "path":"relative/path.png"} or .npy Nx3 cloud.
"""
import argparse,json,math,random
from pathlib import Path
import numpy as np
import torch
from torch import nn
import torch.nn.functional as F
from PIL import Image

def caption(s):
    x=torch.zeros(256)
    for b in s.lower().encode("utf8"):x[b]+=1
    return x/x.norm().clamp(min=1)

class Images(nn.Module):
    def __init__(self):
        super().__init__()
        self.cond=nn.Sequential(nn.Linear(257,128),nn.SiLU(),nn.Linear(128,32))
        self.enc=nn.Sequential(nn.Conv2d(35,64,3,padding=1),nn.SiLU(),nn.Conv2d(64,96,4,2,1),nn.SiLU(),nn.Conv2d(96,128,4,2,1),nn.SiLU())
        self.mid=nn.Sequential(nn.Conv2d(128,128,3,padding=1),nn.SiLU(),nn.Conv2d(128,128,3,padding=1),nn.SiLU())
        self.dec=nn.Sequential(nn.ConvTranspose2d(128,96,4,2,1),nn.SiLU(),nn.ConvTranspose2d(96,64,4,2,1),nn.SiLU(),nn.Conv2d(64,3,3,padding=1))
    def forward(self,x,cond,t):
        c=self.cond(torch.cat((cond,t[:,None]),1))[:,:,None,None].expand(-1,-1,x.shape[2],x.shape[3])
        h=self.enc(torch.cat((x,c),1))
        return self.dec(h+self.mid(h))

class Clouds(nn.Module):
    def __init__(self):
        super().__init__()
        self.enc=nn.Sequential(nn.Linear(3,64),nn.ReLU(),nn.Linear(64,128),nn.ReLU())
        self.stats=nn.Linear(128+256,128)
        self.dec=nn.Sequential(nn.Linear(64+256,256),nn.ReLU(),nn.Linear(256,512),nn.ReLU(),nn.Linear(512,256*3),nn.Tanh())
    def decode(self,z,c):return self.dec(torch.cat((z,c),1)).reshape(-1,256,3)
    def forward(self,x,c):
        mu,logvar=self.stats(torch.cat((self.enc(x).amax(1),c),1)).chunk(2,1)
        logvar=logvar.clamp(-10,10)
        return self.decode(mu+torch.randn_like(mu)*torch.exp(.5*logvar),c),mu,logvar

def item(row,base,kind):
    c=caption(row["caption"]);p=base/row["path"]
    if kind=="image":
        x=np.asarray(Image.open(p).convert("RGB").resize((64,64)),dtype=np.float32)/127.5-1
        return torch.from_numpy(x).permute(2,0,1),c
    x=np.load(p,allow_pickle=False).astype(np.float32)
    if x.ndim!=2 or x.shape[1]!=3 or not len(x) or not np.isfinite(x).all():raise ValueError("Invalid point cloud")
    x=x-x.mean(0);x=x/max(float(np.abs(x).max()),1e-6)
    ids=np.random.choice(len(x),256,replace=len(x)<256)
    return torch.from_numpy(x[ids]),c

def schedule(device):
    beta=torch.linspace(.0001,.02,100,device=device)
    return beta,1-beta,torch.cumprod(1-beta,0)

def train(a,model,device):
    manifest=Path(a.data);rows=[json.loads(line) for line in manifest.read_text(encoding="utf8").splitlines() if line.strip()]
    if len(rows)<2:raise ValueError("At least two examples")
    random.shuffle(rows);hold=rows[:max(1,len(rows)//10)];rows=rows[len(hold):]
    opt=torch.optim.AdamW(model.parameters(),lr=2e-4);path=Path(a.weights)
    if a.resume and path.is_file():
        state=torch.load(path,map_location=device,weights_only=True);model.load_state_dict(state["model"]);opt.load_state_dict(state["optimizer"])
    beta,alpha,abar=schedule(device)
    def calc(batch):
        x,c=map(lambda v:torch.stack(v).to(device),zip(*(item(r,manifest.parent,a.kind) for r in batch)))
        if a.kind=="image":
            t=torch.randint(0,100,(len(x),),device=device);noise=torch.randn_like(x);ab=abar[t,None,None,None]
            return F.mse_loss(model(ab.sqrt()*x+(1-ab).sqrt()*noise,c,t.float()/99),noise)
        pred,mu,lv=model(x,c);dist=torch.cdist(pred,x).square()
        return dist.min(1).values.mean()+dist.min(2).values.mean()-.0001*(1+lv-mu.square()-lv.exp()).mean()
    for i in range(a.steps):
        loss=calc(random.choices(rows,k=a.batch));opt.zero_grad(set_to_none=True);loss.backward();torch.nn.utils.clip_grad_norm_(model.parameters(),1);opt.step()
        if i%100==0 or i+1==a.steps:
            with torch.no_grad():val=calc(hold[:a.batch])
            print("step",i+1,"loss",float(loss.detach()),"holdout",float(val),flush=True)
            tmp=path.with_suffix(".tmp");torch.save({"model":model.state_dict(),"optimizer":opt.state_dict()},tmp);tmp.replace(path)

def generate(a,model,device):
    state=torch.load(a.weights,map_location=device,weights_only=True);model.load_state_dict(state["model"]);model.eval();c=caption(a.prompt)[None].to(device)
    with torch.no_grad():
        if a.kind=="image":
            beta,alpha,abar=schedule(device);x=torch.randn(1,3,64,64,device=device)
            for i in reversed(range(100)):
                t=torch.full((1,),i/99,device=device);eps=model(x,c,t)
                x=(x-(beta[i]/(1-abar[i]).sqrt())*eps)/alpha[i].sqrt()
                if i:x=x+beta[i].sqrt()*torch.randn_like(x)
            rgb=((x[0].clamp(-1,1)+1)*127.5).byte().permute(1,2,0).cpu().numpy();Image.fromarray(rgb).save(a.output)
        else:
            points=model.decode(torch.randn(1,64,device=device),c)[0].cpu().numpy()
            Path(a.output).write_text("# Tork AI experimental point cloud (no faces)\n"+"".join("v %.6f %.6f %.6f\n"%tuple(v) for v in points),encoding="utf8")
def main():
    p=argparse.ArgumentParser();p.add_argument("kind",choices=["image","cloud"]);p.add_argument("mode",choices=["train","generate"]);p.add_argument("--data");p.add_argument("--weights",required=True);p.add_argument("--steps",type=int,default=2000);p.add_argument("--batch",type=int,default=8);p.add_argument("--resume",action="store_true");p.add_argument("--prompt",default="");p.add_argument("--output");a=p.parse_args();device="cuda" if torch.cuda.is_available() else "cpu"
    model=(Images() if a.kind=="image" else Clouds()).to(device)
    if a.mode=="train":train(a,model,device)
    else:generate(a,model,device)
if __name__=="__main__":main()
