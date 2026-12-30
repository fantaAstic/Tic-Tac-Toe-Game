"""HTTP API, isolated browser-session state, validation and original console mode."""
import sys, urllib.request, urllib.parse, urllib.error, http.cookiejar, json, subprocess
from common import server, java_command

artifact=sys.argv[1] if len(sys.argv)>1 else "target/noughts-and-crosses-2.0.0.jar"

def client(): return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def request(opener,base,path,fields=None,headers=None,expected=200):
    headers=headers if headers is not None else ({"X-Game-Request":"1"} if fields is not None else {})
    body=urllib.parse.urlencode(fields).encode() if fields is not None else None
    req=urllib.request.Request(base+path,data=body,headers=headers)
    try: res=opener.open(req,timeout=15)
    except urllib.error.HTTPError as err: res=err
    with res:
        assert res.status==expected,(res.status,path,res.read())
        data=res.read()
        return json.loads(data) if "application/json" in res.headers.get("Content-Type","") else data,res.headers

with server(artifact) as base:
    first,second=client(),client()
    def get(path="/api/state",expected=200,who=first): return request(who,base,path,expected=expected)
    s,h=get(); other,_=get(who=second)
    assert s==other and s["moves"]==0
    assert "HttpOnly" in h["Set-Cookie"] and "SameSite=Strict" in h["Set-Cookie"]
    assert h["Cache-Control"]=="no-store"
    html,headers=get("/")
    assert b"Noughts" in html and b"app.js" in html and headers["Content-Security-Policy"]
    for asset in ("/style.css","/app.js","/favicon.svg"): assert get(asset)[0]
    get("/missing",404);get("/api/move",405)
    def do(path,**fields):
        global s
        s,_=request(first,base,"/api/"+path,{"revision":s["revision"],**fields})
        return s
    request(first,base,"/api/move",{"row":0,"col":0,"revision":0},headers={},expected=403)
    request(first,base,"/api/move",{"row":-1,"col":0,"revision":0},expected=409)
    request(first,base,"/api/move",{"row":"bad","col":0,"revision":0},expected=400)
    request(first,base,"/api/rematch",{"revision":0},expected=409)
    request(first,base,"/api/configure",{"revision":0,"xName":"","oName":"B"},expected=400)
    assert get()[0]==s
    do("configure",mode="LOCAL",xName='Alice "<>&',oName="Bob",difficulty="HARD",humanMark="X")
    assert s["xName"]=='Alice "<>&'
    for idx in [0,3,1,4,2]:
        do("move",row=idx//3,col=idx%3)
        if idx==0:
            request(first,base,"/api/move",{"row":0,"col":0,"revision":s["revision"]},expected=409)
            assert get()[0]==s
            request(first,base,"/api/move",{"row":2,"col":2,"revision":0},expected=409)
    assert s["status"]=="WIN" and s["winner"]=="X" and s["winning"]==[0,1,2] and s["xWins"]==1
    assert get()[0]==s and get(who=second)[0]==other
    request(first,base,"/api/move",{"row":2,"col":2,"revision":s["revision"]},expected=409)
    request(first,base,"/api/restart",{"revision":s["revision"]},expected=409)
    do("rematch");assert s["round"]==2 and s["xWins"]==1 and s["moves"]==0
    do("move",row=0,col=0);do("restart");assert s["round"]==2 and s["moves"]==0 and s["xWins"]==1
    for idx in [0,1,2,4,3,5,7,6,8]: do("move",row=idx//3,col=idx%3)
    assert s["status"]=="DRAW" and s["draws"]==1
    for difficulty in ["EASY","MEDIUM","HARD"]:
        for mark in ["X","O"]:
            do("configure",mode="COMPUTER",difficulty=difficulty,humanMark=mark,xName="Human",oName="Human")
            assert s["moves"]==(mark=="O") and s["turn"]==mark and s["xWins"]==s["oWins"]==s["draws"]==0
            while s["status"]=="PLAYING":
                idx=s["board"].index(None);do("move",row=idx//3,col=idx%3)
            assert s["xWins"]+s["oWins"]+s["draws"]==1
            if difficulty=="HARD": assert s["winner"]!=mark
            do("rematch");assert s["round"]==2 and s["turn"]==mark
    print("PASS: static assets, health, session isolation, request validation, stale revisions, wins, draws, restart, rematch, both marks and all AI difficulties")

console=subprocess.run(java_command(artifact,console=True),input="Alice\nBob\nnot a number\n-1\n0\n0\n0\n1\n0\n0\n1\n1\n1\n0\n2\nn\n",text=True,capture_output=True,timeout=10)
assert console.returncode==0 and "Enter a whole number." in console.stdout and "OUT_OF_BOUNDS" in console.stdout,console.stdout
assert "The winner is: Alice (X)" in console.stdout, console.stdout
eof=subprocess.run(java_command(artifact,console=True),input="",text=True,capture_output=True,timeout=5)
assert eof.returncode==0
print("PASS: console named players, invalid input recovery, EOF and winner")
