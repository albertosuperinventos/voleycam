#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Descarga los escudos de las 8 selecciones provinciales andaluzas desde favoley.
Correr en la Raspberry (residencial; desde datacenter favoley bloquea).
Guarda ./escudos/<provincia>.<ext>

    python3 descargar_escudos.py
"""
import os
import requests

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "escudos")
UA = ("Mozilla/5.0 (X11; Linux aarch64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/131.0 Safari/537.36")

# provincia -> clave k del escudo (masculina y femenina comparten escudo)
ESCUDOS = {
    "almeria": "Y2x1YmVzLzI3Mi9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvX2JkZjRlMTE3N2U1MjFiOGI2OTM2LmpwZw",
    "cadiz":   "Y2x1YmVzLzI3OS9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvX2EwYjBmYWU3NjQ2MDI4YTU4NDA2LmpwZWc",
    "cordoba": "Y2x1YmVzLzI3Ni9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvXzYyMWU5OThjZWQwYzk4MTkyNmNiLmpwZWc",
    "granada": "Y2x1YmVzLzI3NC9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvXzEzMWI4NWY4NjQ5ZWYyOGFmM2IwLmpwZWc",
    "huelva":  "Y2x1YmVzLzI4MC9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvXzE2Mzc5NzExZDEzNzJkYzJiYThlLmpwZw",
    "jaen":    "Y2x1YmVzLzI3NS9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvXzQ3Yzg3YTcwMTg4YWUzY2RmMWM5LmpwZw",
    "malaga":  "Y2x1YmVzLzI3Ny9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvXzVkNzQ4YmQ2ZmI1MDJkMWUxMWY4LmpwZw",
    "sevilla": "Y2x1YmVzLzI3OC9mb3JtdWxhcmlvcy9jbHViX2xvZ28vY2x1Yl9sb2dvX2ZkMjRhYzc0ODkwZWRiOGQ1YjIwLmpwZw",
}


def main():
    os.makedirs(OUT, exist_ok=True)
    s = requests.Session()
    s.headers.update({"User-Agent": UA, "Referer": "https://favoley.net/"})
    for prov, k in ESCUDOS.items():
        try:
            r = s.get("https://favoley.net/publico/r2_media.php",
                     params={"k": k}, timeout=25, allow_redirects=True)
            ct = r.headers.get("content-type", "")
            ext = "png" if "png" in ct else "jpg"
            path = os.path.join(OUT, f"{prov}.{ext}")
            with open(path, "wb") as f:
                f.write(r.content)
            print("OK", prov, len(r.content), "bytes ->", path)
        except Exception as e:
            print("ERROR", prov, e)


if __name__ == "__main__":
    main()
