"""Original byte-level causal Transformer; random initialization."""
import torch
from torch import nn
CONTEXT=256
VOCAB=259
PAD=256
BOS=257
EOS=258

class Block(nn.Module):
    def __init__(self,d,heads):
        super().__init__()
        self.heads=heads
        self.width=d//heads
        self.n1=nn.LayerNorm(d)
        self.n2=nn.LayerNorm(d)
        self.qkv=nn.Linear(d,3*d)
        self.proj=nn.Linear(d,d)
        self.ff=nn.Sequential(nn.Linear(d,4*d),nn.GELU(),nn.Linear(4*d,d))
        self.register_buffer("causal",torch.tril(torch.ones(CONTEXT,CONTEXT,dtype=torch.bool)))
    def forward(self,x,valid):
        b,t,d=x.shape
        q,k,v=self.qkv(self.n1(x)).reshape(b,t,3,self.heads,self.width).permute(2,0,3,1,4).unbind(0)
        score=(q@k.transpose(-1,-2))*(self.width**-.5)
        mask=self.causal[:t,:t][None,None,:,:] & valid[:,None,None,:]
        a=torch.softmax(score.masked_fill(~mask,-1e4),dim=-1)
        x=x+self.proj((a@v).transpose(1,2).reshape(b,t,d))
        return x+self.ff(self.n2(x))

class TorkLM(nn.Module):
    def __init__(self,d=192,layers=6,heads=6):
        super().__init__()
        assert d%heads==0
        self.config={"d":d,"layers":layers,"heads":heads}
        self.tokens=nn.Embedding(VOCAB,d)
        self.position=nn.Embedding(CONTEXT,d)
        self.blocks=nn.ModuleList([Block(d,heads) for _ in range(layers)])
        self.norm=nn.LayerNorm(d)
        self.head=nn.Linear(d,VOCAB,bias=False)
    def forward(self,ids):
        valid=ids!=PAD
        pos=torch.clamp(valid.long().cumsum(dim=1)-1,min=0)
        x=self.tokens(ids)+self.position(pos)
        for block in self.blocks:x=block(x,valid)
        return self.head(self.norm(x))

class LastToken(nn.Module):
    def __init__(self,model):
        super().__init__()
        self.model=model
    def forward(self,input_ids):
        return self.model(input_ids)[:,-1,:]
