import sys, json, wave, numpy as np, os, csv, shutil
sys.path.insert(0,'outils')
from segments import load, SR
segs={}
for f in ('seg_meows.json','seg_autres.json'):
    for s in json.load(open(f)): segs[(s['id'],s['k'])]=(s['a'],s['b'])
def seg(i,k): return segs[(str(i),k)]
def t(a,b): return (int(a*SR),int(b*SR))
choix={
 'miaou_montant':[(120160,0),(120160,2),(120160,3),(120160,4),(120160,6),(362327,0),(763906,0)],
 'miaou_neutre':[(110011,0),(262314,0),(381761,0),(813113,0),(668817,0),(859734,0),(698633,0),(64015,0),(120160,1),(120160,5),(156643,0),(845517,1)],
 'miaou_descendant':[(795848,0),(479272,0),(686775,0),(732521,0),(412017,0)],
 'plaintif':[(528743,0),(532215,0),(826683,1),(826683,4),(440735,0),(741166,0),(741166,1),(406613,0)],
 'trille':[(668825,0),(844502,0),(200336,2),(200336,3),(200336,4),(200336,5),(200336,7)],
 'pepiement':[(451250,t(0.45,0.95)),(451250,t(2.55,3.05)),(451250,t(4.85,5.35)),(451250,t(6.42,6.85))],
 'claquetement':[(850110,t(0,4.4)),(850108,t(0,3.0))],
 'ronron':[(575933,0),(585775,0),(126151,t(0.06,7.0))],
 'grognement':[(846957,0),(679954,0)],
 'feulement':[(146963,0),(826834,0),(485952,0),(819958,0)],
}
titles={}; users={}
for r in csv.reader(open('outils/all.tsv'),delimiter='\t'): titles[r[1]]=r[5]; users[r[1]]=r[2]
dest=sys.argv[1]; shutil.rmtree(dest,ignore_errors=True)
credits=[]
for pool,lst in choix.items():
    os.makedirs(f'{dest}/{pool}',exist_ok=True)
    for n,(i,k) in enumerate(lst):
        x=load(f'dl/fs/{i}.wav')
        a,b=(seg(i,k) if isinstance(k,int) else k)
        a=max(0,a-int(0.02*SR)); b=min(len(x),b+int(0.03*SR))
        s=x[a:b].copy()
        if pool not in ('ronron','grognement'):
            # coupe les grondements sous 150 Hz
            S=np.fft.rfft(s); f=np.fft.rfftfreq(len(s),1/SR); S[f<150]*=np.clip((f[f<150]-80)/70,0,1); s=np.fft.irfft(S,len(s))
        fade=int(0.015*SR); s[:fade]*=np.linspace(0,1,fade); s[-fade*2:]*=np.linspace(1,0,fade*2)
        # même volume perçu pour tous : RMS des passages actifs à -18 dBFS, crête max -1 dBFS
        e=np.array([np.sqrt(np.mean(s[j:j+512]**2)) for j in range(0,max(1,len(s)-512),256)])
        act=e[e>e.max()*0.25]; rms=np.sqrt(np.mean(act**2))
        g=min(10**(-18/20)/rms, 10**(-1/20)/np.abs(s).max())
        s=s*g
        nom=f'{pool}/{n+1:02d}.wav'
        w=wave.open(f'{dest}/{nom}','wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(s,-1,1)*32767).astype(np.int16).tobytes()); w.close()
        credits.append((nom,str(i),users.get(str(i),'?'),titles.get(str(i),'?')))
with open(f'{dest}/CREDITS.tsv','w') as f:
    for c in credits: f.write('\t'.join(c)+'\n')
print(len(credits), 'clips')
