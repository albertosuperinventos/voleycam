#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
VoleyCam · Recolector de torneos de favoley -> Firebase (proyecto albert).

Corre en la Raspberry (IP residencial, pasa el anti-bots de favoley).
Lee la clasificacion y el calendario de cada torneo/grupo configurado en
torneos.json y lo escribe en Firebase: torneos/<id>.
La web docs/torneo.html lee de ahi. No toca la APK.

Requisitos (en la Pi):
    pip3 install requests beautifulsoup4 firebase-admin
Clave de cuenta de servicio del proyecto voleycam-6d692 en:
    ./serviceAccount.json   (NO subir a GitHub)

Uso:
    python3 poller.py              # una pasada
    (en cron cada 1-2 min)
"""

import json
import os
import re
import sys
import time
from datetime import datetime, timezone

import requests
from bs4 import BeautifulSoup

import firebase_admin
from firebase_admin import credentials, db

BASE = "https://favoley.net/publico/seccion.php"
DETALLE = "https://favoley.net/publico/competicion_partido_datos.php"
DB_URL = "https://voleycam-6d692-default-rtdb.europe-west1.firebasedatabase.app"
HERE = os.path.dirname(os.path.abspath(__file__))
SA_PATH = os.path.join(HERE, "serviceAccount.json")
CFG_PATH = os.path.join(HERE, "torneos.json")

UA = ("Mozilla/5.0 (X11; Linux aarch64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/131.0 Safari/537.36")

session = requests.Session()
session.headers.update({"User-Agent": UA, "Referer": "https://favoley.net/"})


def log(*a):
    print(datetime.now().strftime("%H:%M:%S"), *a, flush=True)


def fetch(params):
    """Pide una vista de favoley y devuelve el HTML (o None)."""
    for intento in range(3):
        try:
            r = session.get(BASE, params=params, timeout=25)
            if r.status_code == 200 and "portal-" in r.text:
                return r.text
            log("  aviso: status", r.status_code, "len", len(r.text))
        except Exception as e:
            log("  error fetch:", e)
        time.sleep(2)
    return None


def txt(el):
    return el.get_text(" ", strip=True) if el else ""


def parse_clasificacion(html):
    """table.portal-clasificacion-tabla -> lista de filas."""
    soup = BeautifulSoup(html, "html.parser")
    tabla = soup.select_one("table.portal-clasificacion-tabla")
    if not tabla:
        return []
    cols = ["pos", "equipo", "pts", "pj", "pg", "pp", "pg3", "pg2",
            "pp1", "pp0", "sf", "sc", "cs", "pf", "pc", "cp"]
    filas = []
    for tr in tabla.select("tbody tr"):
        celdas = [txt(td) for td in tr.find_all(["td", "th"])]
        if len(celdas) < 3:
            continue
        fila = {}
        for i, c in enumerate(cols):
            fila[c] = celdas[i] if i < len(celdas) else ""
        filas.append(fila)
    return filas


def logo_url(img):
    if not img:
        return ""
    src = img.get("src") or ""
    if src.startswith("/"):
        return "https://favoley.net" + src
    return src


def parse_partidos(html):
    """Botones .portal-comp-partido de una jornada."""
    soup = BeautifulSoup(html, "html.parser")
    out = []
    for b in soup.select(".portal-comp-partido"):
        head = b.select_one(".portal-comp-partido-head")
        jornada = txt(head.find("strong")) if head else ""
        estado = txt(head.find("em")) if head else ""
        prog = b.select_one(".portal-comp-partido-programacion")
        cuando, sede = "", ""
        if prog:
            spans = prog.find_all("span", recursive=False)
            # el primer span suele ser el icono; el que tiene la fecha es el de texto
            for s in prog.find_all(["span"]):
                t = txt(s)
                if re.search(r"\d{2}-\d{2}-\d{4}", t):
                    cuando = t
                    break
            sede = txt(prog.find("small"))
        equipos = []
        for e in b.select(".portal-comp-partido-equipo"):
            equipos.append({
                "nombre": txt(e.find("b")),
                "logo": logo_url(e.find("img")),
                "sets": txt(e.find("strong")),
            })
        out.append({
            "id": b.get("data-id-partido", ""),
            "jornada": jornada,
            "estado": estado,
            "cuando": cuando,
            "sede": sede,
            "local": equipos[0] if len(equipos) > 0 else {},
            "visitante": equipos[1] if len(equipos) > 1 else {},
        })
    return out


def jornadas_de(html):
    """Lee el selector de jornadas; devuelve [numeros] o [None]."""
    soup = BeautifulSoup(html, "html.parser")
    sel = soup.select_one("#portalJornadaSelect")
    nums = []
    if sel:
        for o in sel.find_all("option"):
            m = re.search(r"jornada=(\d+)", o.get("value", ""))
            if m:
                nums.append(int(m.group(1)))
    return nums or [None]


def detalle_partido(pid):
    """Marcador en vivo de un partido (sets + parciales). SOLO marcador:
    nunca se guardan plantillas ni designaciones (nombres de personas)."""
    if not pid:
        return None
    try:
        r = session.get(DETALLE, params={"id": pid}, timeout=20,
                        headers={"X-Requested-With": "XMLHttpRequest"})
        j = r.json()
        d = (j or {}).get("datos") or {}
        p = d.get("partido") or {}
        parc = []
        for s in (d.get("parciales") or []):
            parc.append({
                "set": s.get("numero_set"),
                "local": s.get("puntos_local"),
                "visitante": s.get("puntos_visitante"),
            })
        return {
            "estado": p.get("estado", ""),
            "sets_local": p.get("sets_local"),
            "sets_visitante": p.get("sets_visitante"),
            "parciales": parc,
        }
    except Exception as e:
        log("  error detalle", pid, e)
        return None


def recolecta_grupo(tid, g):
    """Clasificacion + calendario de un grupo (fase, grupo)."""
    base = {"seccion": "competicion", "id": tid, "fase": g["fase"], "grupo": g["grupo"]}

    html_cl = fetch({**base, "vista": "clasificacion"})
    clasificacion = parse_clasificacion(html_cl) if html_cl else []

    html_ca = fetch({**base, "vista": "calendario"})
    calendario = []
    if html_ca:
        for j in jornadas_de(html_ca):
            h = html_ca if j is None else fetch({**base, "vista": "calendario", "jornada": j})
            if h:
                calendario.extend(parse_partidos(h))

    # Marcador en vivo: solo de partidos que no sean "próximo"
    for p in calendario:
        est = (p.get("estado") or "").lower()
        if p.get("id") and not est.startswith("pr"):
            d = detalle_partido(p["id"])
            if d:
                p["parciales"] = d["parciales"]
                if d.get("sets_local") is not None:
                    p["sets_local"] = d["sets_local"]
                if d.get("sets_visitante") is not None:
                    p["sets_visitante"] = d["sets_visitante"]

    return {
        "nombre": g.get("nombre", f"Fase {g['fase']} grupo {g['grupo']}"),
        "fase": g["fase"],
        "grupo": g["grupo"],
        "clasificacion": clasificacion,
        "calendario": calendario,
    }


def main():
    if not os.path.exists(SA_PATH):
        log("FALTA la clave de cuenta de servicio:", SA_PATH)
        sys.exit(1)
    with open(CFG_PATH, encoding="utf-8") as f:
        cfg = json.load(f)

    cred = credentials.Certificate(SA_PATH)
    firebase_admin.initialize_app(cred, {"databaseURL": DB_URL})

    for t in cfg.get("torneos", []):
        if not t.get("activo"):
            continue
        tid = t["id"]
        log("Torneo", tid, t.get("nombre", ""))
        grupos = {}
        for g in t.get("grupos", []):
            log("  grupo", g.get("nombre", ""), "(fase", g["fase"], "grupo", g["grupo"], ")")
            grupos[g["clave"]] = recolecta_grupo(tid, g)
        data = {
            "nombre": t.get("nombre", str(tid)),
            "activo": True,
            "actualizado": int(time.time() * 1000),
            "grupos": grupos,
        }
        db.reference(f"torneos/{tid}").set(data)
        log("  escrito en Firebase torneos/%s" % tid)


if __name__ == "__main__":
    main()
