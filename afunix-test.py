import socket, os
p = r"D:\travel-guide\afunix-test.sock"
try:
    s = socket.socket(socket.AF_UNIX, socket.SOCK_STREAM)
    s.bind(p)
    s.listen(1)
    print("bind OK, exists:", os.path.exists(p))
    s.close()
    os.remove(p)
    print("delete OK")
except Exception as e:
    print("FAILED:", type(e).__name__, e)
