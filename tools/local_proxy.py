#!/usr/bin/env python3
"""Minimal local CONNECT forwarder — sandbox helper only.

Chromium does not send pre-emptive Proxy-Authorization to the authenticated
egress proxy, so browser traffic goes through this forwarder on
127.0.0.1:18080. It adds the Proxy-Authorization header from the
``https_proxy`` environment variable and relays the tunnelled bytes.

Usage:  python3 tools/local_proxy.py   (keep running in a separate terminal)
Then point Chrome at --proxy-server=http://127.0.0.1:18080.

Only used inside this sandbox. On a normal machine the suite talks to the
egress proxy (or the internet) directly and this script is never started.
"""
import base64
import os
import socket
import threading
from urllib.parse import urlparse

LISTEN_HOST = "127.0.0.1"
LISTEN_PORT = 18080
BUF = 65536


def relay(src, dst):
    try:
        while True:
            data = src.recv(BUF)
            if not data:
                break
            dst.sendall(data)
    except OSError:
        pass
    finally:
        for s in (src, dst):
            try:
                s.shutdown(socket.SHUT_RDWR)
            except OSError:
                pass
            s.close()


def handle(client):
    try:
        request = b""
        while b"\r\n\r\n" not in request:
            chunk = client.recv(4096)
            if not chunk:
                return
            request += chunk
        first_line = request.split(b"\r\n", 1)[0].decode("iso-8859-1")
        parts = first_line.split(" ")
        if len(parts) < 2 or parts[0].upper() != "CONNECT":
            client.sendall(b"HTTP/1.1 405 Method Not Allowed\r\n\r\n")
            return
        target = parts[1]  # host:port
        upstream = urlparse(os.environ.get("https_proxy") or os.environ.get("HTTPS_PROXY", ""))
        if not upstream.hostname:
            client.sendall(b"HTTP/1.1 500 No Upstream Proxy\r\n\r\n")
            return
        tunnel = socket.create_connection((upstream.hostname, upstream.port or 3128), timeout=30)
        headers = f"CONNECT {target} HTTP/1.1\r\nHost: {target}\r\n"
        if upstream.username:
            creds = base64.b64encode(
                f"{upstream.username}:{upstream.password or ''}".encode()
            ).decode()
            headers += f"Proxy-Authorization: Basic {creds}\r\n"
        headers += "\r\n"
        tunnel.sendall(headers.encode())
        reply = b""
        while b"\r\n\r\n" not in reply:
            chunk = tunnel.recv(4096)
            if not chunk:
                return
            reply += chunk
        if b" 200 " not in reply.split(b"\r\n", 1)[0]:
            client.sendall(b"HTTP/1.1 502 Bad Gateway\r\n\r\n")
            tunnel.close()
            return
        client.sendall(b"HTTP/1.1 200 Connection Established\r\n\r\n")
        t1 = threading.Thread(target=relay, args=(client, tunnel), daemon=True)
        t2 = threading.Thread(target=relay, args=(tunnel, client), daemon=True)
        t1.start()
        t2.start()
        t1.join()
        t2.join()
    except OSError:
        pass
    finally:
        try:
            client.close()
        except OSError:
            pass


def main():
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    server.bind((LISTEN_HOST, LISTEN_PORT))
    server.listen(32)
    print(f"local CONNECT forwarder listening on {LISTEN_HOST}:{LISTEN_PORT}", flush=True)
    while True:
        client, _ = server.accept()
        threading.Thread(target=handle, args=(client,), daemon=True).start()


if __name__ == "__main__":
    main()
