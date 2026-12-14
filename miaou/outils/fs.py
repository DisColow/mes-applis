import re,sys,urllib.parse,subprocess,html
q=sys.argv[1]
url='https://freesound.org/search/?q='+urllib.parse.quote_plus(q)+'&f=license%3A%22Creative+Commons+0%22'
s=subprocess.run(['curl','-s','-A','Mozilla/5.0',url],capture_output=True,text=True).stdout
for m in re.finditer(r'data-sound-id="(\d+)"\s+data-username="([^"]+)".*?data-mp3="([^"]+)".*?data-title="([^"]*)"\s+data-duration="([^"]+)".*?data-num-downloads="(\d+)"',s,re.S):
    i,u,mp3,t,d,n=m.groups()
    print(f"{i}\t{u}\t{float(d):.1f}s\t{n}dl\t{html.unescape(t)}\t{mp3}", flush=True)
