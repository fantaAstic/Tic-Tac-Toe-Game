"""Run tests against an isolated local Java server, never a deployed instance."""
import contextlib, os, socket, subprocess, time, urllib.request
from pathlib import Path

def java_command(artifact, console=False):
    path = Path(artifact).resolve()
    if path.is_dir():
        return ["java", "-cp", str(path), "game.NaughtsAndCrosses" if console else "game.WebServer"]
    return ["java", "-cp", str(path), "game.NaughtsAndCrosses"] if console else ["java", "-jar", str(path)]

@contextlib.contextmanager
def server(artifact):
    with socket.socket() as sock:
        sock.bind(("127.0.0.1",0))
        port=sock.getsockname()[1]
    base=f"http://127.0.0.1:{port}"
    process=subprocess.Popen(java_command(artifact),env={**os.environ,"HOST":"127.0.0.1","PORT":str(port),"SECURE_COOKIE":"false"},stdout=subprocess.DEVNULL)
    try:
        for _ in range(120):
            if process.poll() is not None: raise RuntimeError("Java server exited")
            try:
                with urllib.request.urlopen(base+"/health",timeout=1) as res:
                    if res.status==200: break
            except OSError: time.sleep(.1)
        else: raise RuntimeError("Java server failed to start")
        yield base
    finally:
        process.terminate()
        try: process.wait(timeout=5)
        except subprocess.TimeoutExpired: process.kill();process.wait()
