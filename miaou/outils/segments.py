import numpy as np, wave, sys, json
SR=22050
def load(f):
    w=wave.open(f); return np.frombuffer(w.readframes(w.getnframes()),dtype=np.int16).astype(float)/32768
def segments(x, seuil_db=-28, mini=0.2, trou=0.12):
    h=256; e=np.array([np.sqrt(np.mean(x[i:i+512]**2)+1e-12) for i in range(0,len(x)-512,h)])
    db=20*np.log10(e/e.max())
    on=db>seuil_db
    segs=[];i=0
    while i<len(on):
        if on[i]:
            j=i
            while j<len(on) and (on[j] or (j+int(trou*SR/h)<len(on) and on[j:j+int(trou*SR/h)].any())): j+=1
            if (j-i)*h/SR>=mini: segs.append((i*h,j*h+512))
            i=j
        else: i+=1
    return segs
def f0(x):
    n=2048; out=[]
    for i in range(0,len(x)-n,512):
        fr=x[i:i+n]*np.hanning(n); S=np.abs(np.fft.rfft(fr,4*n)); fq=np.fft.rfftfreq(4*n,1/SR)
        best=None
        for f in np.arange(250,1400,5):
            k=[np.argmin(abs(fq-f*m)) for m in (1,2,3,4)]
            sc=sum(np.log(S[j]+1e-9) for j in k)
            if best is None or sc>best[0]: best=(sc,f)
        out.append(best[1])
    return np.array(out)
if __name__=='__main__':
    res=[]
    for i in sys.argv[1:]:
        x=load(f'dl/fs/{i}.wav')
        for k,(a,b) in enumerate(segments(x)):
            s=x[a:b]; d=len(s)/SR
            c=f0(s); 
            if len(c)>=3:
                t=len(c); deb=np.median(c[t//6:max(t//6+1,t*2//5)]); fin=np.median(c[t*3//5:max(t*3//5+1,t*9//10)])
            else: deb=fin=0
            res.append(dict(id=i,k=k,a=a,b=b,d=round(d,2),deb=float(deb),fin=float(fin),pente=round(float(fin/deb) if deb else 0,2)))
            print(i,k,f"{a/SR:.2f}-{b/SR:.2f}",f"{d:.2f}s",f"f0 {deb:.0f}->{fin:.0f}",f"x{fin/deb if deb else 0:.2f}")
    json.dump(res,open('segments.json','w'))
