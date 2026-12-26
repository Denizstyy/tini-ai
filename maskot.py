#!/usr/bin/env python3
"""Tini: ekranın altında dolaşan, tıklayınca sesli konuşan masaüstü maskotu."""
import os
os.environ["GDK_BACKEND"] = "x11"  # Wayland pencerelerin kendini taşımasına izin vermez.
import fcntl
import json
import queue
import random
import re
import signal
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

import cairo
import gi
gi.require_version("Gdk", "3.0")
gi.require_version("Gtk", "3.0")
gi.require_version("PangoCairo", "1.0")
from gi.repository import Gdk, GLib, Gtk, Pango, PangoCairo

import acilis
import anahtar
import izinler
import secimler
import zihinler

try:  # Üst çubuktaki simge için; yoksa Tini simgesiz çalışır.
    gi.require_version("AyatanaAppIndicator3", "0.1")
    from gi.repository import AyatanaAppIndicator3 as AppIndicator
except (ValueError, ImportError):
    try:
        gi.require_version("AppIndicator3", "0.1")
        from gi.repository import AppIndicator3 as AppIndicator
    except (ValueError, ImportError):
        AppIndicator = None

KOK = Path(__file__).resolve().parent
ADRES = f"http://127.0.0.1:{os.environ.get('TINI_PORT', '3939')}"
# Yalnızca bu bilgisayardaki sunucuyla konuşur, şifreleme gerekmez. Düz urlopen ilk istekte
# OpenSSL'i arka planda yüklüyor; Tini tam o sırada kapanırsa çöküyordu.
SUNUCU = urllib.request.OpenerDirector()
for _tur in (urllib.request.HTTPHandler, urllib.request.HTTPDefaultErrorHandler, urllib.request.HTTPErrorProcessor):
    SUNUCU.add_handler(_tur())
AYAR = secimler.ayarlar()
SESLER = [(f"F{i}", f"Kadın {i}") for i in range(1, 6)] + [(f"M{i}", f"Erkek {i}") for i in range(1, 6)]
B = AYAR["maskot_boyu"]
EN, BOY, UST = 48, 56, 4  # UST: zıplama payı


def katmanlari_oku():
    """SVG'deki her grubu (x, y, genişlik, renk) kutularına çevirir."""
    sonuc = []

    def gez(dugum, ad):
        for c in dugum:
            if c.tag.endswith("}g"):
                gez(c, c.get("id"))
            elif c.tag.endswith("}path"):
                x, y, w = map(int, re.match(r"M(\d+) (\d+)h(\d+)", c.get("d")).groups())
                r = Gdk.RGBA()
                r.parse(c.get("fill"))
                if not sonuc or sonuc[-1][0] != ad:
                    sonuc.append((ad, []))
                sonuc[-1][1].append((x, y, w, (r.red, r.green, r.blue)))
    gez(ET.parse(KOK / "arayuz/maskot.svg").getroot(), None)
    return sonuc


def saydam_pencere():
    p = Gtk.Window(type=Gtk.WindowType.POPUP)
    p.set_app_paintable(True)
    gorsel = p.get_screen().get_rgba_visual()
    if gorsel:
        p.set_visual(gorsel)
    return p


class Balon:
    def __init__(self):
        self.p = saydam_pencere()
        self.p.connect("draw", self.ciz)
        self.metin, self.boyut = "", (1, 1)

    def duzen(self, cr=None):
        d = PangoCairo.create_layout(cr) if cr else self.p.create_pango_layout("")
        d.set_font_description(Pango.FontDescription("Ubuntu Sans Semi-Bold 11"))
        d.set_width(270 * Pango.SCALE)
        d.set_wrap(Pango.WrapMode.WORD_CHAR)
        d.set_text(self.metin, -1)
        return d

    def goster(self, metin):
        self.metin = metin
        if not metin:
            return self.p.hide()
        w, h = self.duzen().get_pixel_size()
        self.boyut = (w + 30, h + 34)
        self.p.resize(*self.boyut)
        self.p.show()
        self.p.input_shape_combine_region(cairo.Region())  # Tıklamaları engellemez.
        self.p.queue_draw()

    def yerlestir(self, orta, alt, alan):
        w, h = self.boyut
        x = max(alan.x + 4, min(int(orta - w / 2), alan.x + alan.width - w - 4))
        self.uc = max(16, min(orta - x, w - 16))
        self.p.move(x, max(alan.y, int(alt - h)))

    def ciz(self, _, cr):
        w, h = self.boyut
        cr.set_operator(cairo.OPERATOR_SOURCE)
        cr.set_source_rgba(0, 0, 0, 0)
        cr.paint()
        cr.set_operator(cairo.OPERATOR_OVER)
        cr.set_antialias(cairo.ANTIALIAS_NONE)
        uc = int(getattr(self, "uc", w / 2))

        def govde(k):
            # Basamaklı köşeler: maskotla aynı piksel dili.
            cr.rectangle(6 + k, k, w - 12 - 2 * k, h - 12 - 2 * k)
            cr.rectangle(3 + k, 3 + k, w - 6 - 2 * k, h - 18 - 2 * k)
            cr.rectangle(k, 6 + k, w - 2 * k, h - 24 - 2 * k)
            for i in range(3):
                g = 9 - 3 * i
                cr.rectangle(uc - g + k, h - 15 + 3 * i, 2 * g - 2 * k, 6)
            cr.fill()
        cr.set_source_rgb(.14, .07, .24)
        govde(0)
        cr.set_source_rgb(1, .97, .93)
        govde(3)
        cr.set_source_rgb(.14, .07, .24)
        cr.move_to(15, 11)
        PangoCairo.show_layout(cr, self.duzen(cr))
        return True


class Tepsi:
    """Üst çubukta (sistem tepsisinde) duran Tini simgesi ve menüsü."""

    def __init__(self, maskot):
        self.m = maskot
        self.g = AppIndicator.Indicator.new(
            "tini-ai", str(KOK / "tepsi-simge.svg"), AppIndicator.IndicatorCategory.APPLICATION_STATUS)
        self.g.set_title("Tini AI")
        menu = Gtk.Menu()
        self.konus = self.oge(menu, self.konus_tikla)
        self.goster = self.oge(menu, maskot.gorunum_degis)
        self.dolas = self.oge(menu, maskot.dolas_degis)
        self.oge(menu, maskot.sohbet_ac, "Yazılı sohbeti aç")
        self.oge(menu, maskot.notlar_ac, "Hatırlatıcılar ve notlar")
        ses = Gtk.MenuItem(label="Ses")
        ses_menu, self.sesler = maskot.ses_menusu()
        ses.set_submenu(ses_menu)
        menu.append(ses)
        self.model = Gtk.MenuItem(label="Model")
        self.model.set_submenu(maskot.model_menusu())
        menu.append(self.model)
        self.izin = Gtk.MenuItem(label="İzinler")
        self.izin.set_submenu(maskot.izin_menusu())
        menu.append(self.izin)
        api = Gtk.MenuItem(label="API")
        api.set_submenu(maskot.api_menusu())
        menu.append(api)
        self.izin_zamani = self.izin_degisti()
        GLib.timeout_add_seconds(2, self.izinlere_bak)
        menu.append(Gtk.SeparatorMenuItem())
        menu.append(maskot.acilis_ogesi())
        self.oge(menu, maskot.kapat, "Kapat")
        menu.show_all()
        self.g.set_menu(menu)
        self.g.set_secondary_activate_target(self.konus)  # Orta tık: konuş.
        self.g.set_status(AppIndicator.IndicatorStatus.ACTIVE)
        self.yenile()

    @staticmethod
    def izin_degisti():
        try:
            return izinler.DOSYA.stat().st_mtime_ns
        except OSError:
            return 0

    def izinlere_bak(self):
        """İzin yazılı sohbetten de eklenebilir; değişince menüyü yeniler."""
        if (z := self.izin_degisti()) != self.izin_zamani:
            self.izin_zamani = z
            self.izin.set_submenu(self.m.izin_menusu())
        return True

    def modele_bak(self, degisti):
        """Yüzde yalnızca başlıkta değişir: menü açıkken altı yeniden kurulmaz."""
        inen = (self.m.modeller or {}).get("inen")
        self.model.set_label(f"Model (%{inen['yuzde']} indi)" if inen else "Model")
        if degisti:
            self.model.set_submenu(self.m.model_menusu())

    def konus_tikla(self):
        if not self.m.gorunur:  # Konuşurken ne yaptığı görünsün.
            self.m.gorunum_degis()
        self.m.konus_ya_da_sus()

    @staticmethod
    def oge(menu, is_, yazi=""):
        o = Gtk.MenuItem(label=yazi)
        o.connect("activate", lambda _: is_())
        menu.append(o)
        return o

    def yenile(self):
        m = self.m
        self.konus.set_label("Sus" if m.konusma else "Konuş")
        self.konus.set_sensitive(m.konusma != "hazirlik")
        self.goster.set_label("Tini'yi gizle" if m.gorunur else "Tini'yi göster")
        self.dolas.set_label("Olduğun yerde dur" if m.dolas else "Dolaş")
        self.dolas.set_sensitive(m.gorunur)
        self.sesler[AYAR["ses"]].set_active(True)


class Maskot:
    def __init__(self):
        self.katmanlar = katmanlari_oku()
        self.p = saydam_pencere()
        self.p.set_default_size(EN * B, (BOY + UST) * B)
        self.p.add_events(Gdk.EventMask.BUTTON_PRESS_MASK | Gdk.EventMask.BUTTON_RELEASE_MASK
                          | Gdk.EventMask.POINTER_MOTION_MASK)
        self.p.connect("draw", self.ciz)
        self.p.connect("button-press-event", self.bas)
        self.p.connect("button-release-event", self.birak)
        self.p.connect("motion-notify-event", self.surukle)
        self.balon = Balon()
        ekran = Gdk.Display.get_default()
        self.monitor = ekran.get_primary_monitor() or ekran.get_monitor(0)
        a = self.alan()
        self.x, self.y = a.x + a.width * .7, float(a.y)  # Yukarıdan düşerek gelir.
        self.hiz_y, self.yon, self.kare = 0.0, -1, 0
        self.hal, self.hal_sonu = "dur", 0
        self.dolas, self.tutulan, self.suruklendi = True, None, False
        self.konusma = None       # None, hazirlik, dinle, dusun, konus
        self.mutlu_sonu = 0
        self.iptal = threading.Event()
        self.tetik = queue.Queue()
        self.kopuk = 0
        self.soylenen = set()     # Zamanı gelip söylenmiş hatırlatıcılar
        self.izin_p = None        # Açık izin penceresi
        self.gorunur = True
        self.modeller = None      # Sunucudan gelen model listesi
        self.model_no = 0         # Bir seçim yapılırken yolda olan eski listeyi ayırt eder.
        self.p.show_all()
        bolge = cairo.Region()
        for _, kutular in self.katmanlar:
            for x, y, w, _r in kutular:
                bolge.union(cairo.RectangleInt(x * B, (y + UST) * B, w * B, B))
        # Yönü değişince de tutsun diye aynalı halini de ekler.
        for i in range(bolge.num_rectangles()):
            r = bolge.get_rectangle(i)
            bolge.union(cairo.RectangleInt(EN * B - r.x - r.width, r.y, r.width, r.height))
        self.p.input_shape_combine_region(bolge)
        self.tepsi = None
        if AppIndicator:
            try:
                self.tepsi = Tepsi(self)
            except Exception as h:
                print("Tepsi simgesi açılamadı:", repr(h), file=sys.stderr, flush=True)
        GLib.timeout_add(40, self.adim)
        GLib.timeout_add_seconds(5, self.motor_bak)
        GLib.timeout_add_seconds(2, self.calana_bak)
        GLib.unix_signal_add(GLib.PRIORITY_DEFAULT, signal.SIGUSR1, self.kisayol)  # tini konus
        self.motor_bak()
        threading.Thread(target=self.ses_dongusu, daemon=True).start()

    def alan(self):
        return self.monitor.get_workarea()

    # --- hareket ---
    def adim(self):
        self.kare += 1
        a, simdi = self.alan(), time.time()
        zemin = a.y + a.height - (BOY + UST) * B + B
        if self.tutulan is None:
            if self.y < zemin:
                self.hiz_y += 1.6
                self.y = min(zemin, self.y + self.hiz_y)
            else:
                self.y, self.hiz_y = zemin, 0.0
                if self.konusma or not self.dolas:
                    self.hal = "dur"
                elif simdi > self.hal_sonu:
                    self.hal = random.choices(("yuru", "dur", "zipla"), (6, 4, 1))[0]
                    self.hal_sonu = simdi + random.uniform(3, 9)
                    self.yon = random.choice((-1, 1))
                    if self.hal == "zipla":
                        self.hiz_y, self.hal_sonu = -13.0, simdi + 1.5
                        self.y -= 1
                if self.hal == "yuru":
                    self.x += self.yon * 1.6
            sol, sag = a.x, a.x + a.width - EN * B
            if not sol < self.x < sag:
                self.x = min(max(self.x, sol), sag)
                self.yon = 1 if self.x <= sol else -1
        self.p.move(int(self.x), int(self.y))
        if self.balon.metin:
            self.balon.yerlestir(self.x + EN * B / 2, self.y + UST * B, a)
        if self.kare % 2 == 0:
            self.p.queue_draw()
        return True

    def ciz(self, _, cr):
        cr.set_operator(cairo.OPERATOR_SOURCE)
        cr.set_source_rgba(0, 0, 0, 0)
        cr.paint()
        cr.set_operator(cairo.OPERATOR_OVER)
        cr.set_antialias(cairo.ANTIALIAS_NONE)
        if self.yon > 0:
            cr.translate(EN * B, 0)
            cr.scale(-1, 1)
        cr.scale(B, B)
        cr.translate(0, UST)
        k = self.kare
        yuru = self.hal == "yuru" and self.tutulan is None and self.hiz_y == 0
        faz = k // 5 % 4
        kafa = (1 if faz % 2 else 0) if yuru else (1 if k // 22 % 2 else 0)
        mutlu = time.time() < self.mutlu_sonu or self.tutulan is not None
        kirp = k % 110 < 4
        agiz = self.konusma == "konus" and k // 4 % 2
        for ad, kutular in self.katmanlar:
            dx = dy = 0
            if ad == "mutlu-gozler" and not mutlu or ad == "gozler" and (mutlu or kirp):
                if not (ad == "mutlu-gozler" and kirp):
                    continue
            if ad == "agiz-acik" and not (agiz or mutlu) or ad == "agiz-kapali" and (agiz or mutlu):
                continue
            if ad == "sol-ayak" and yuru:
                dy = -2 if faz == 0 else 0
            elif ad == "sag-ayak" and yuru:
                dy = -2 if faz == 2 else 0
            elif ad == "kuyruk":
                dy = k // 12 % 2
            elif ad in ("beden", "sol-ayak", "sag-ayak"):
                pass
            else:
                dy = kafa
                if self.konusma == "dusun":
                    dx = -1
                if ad in ("sol-kulak", "sag-kulak") and self.konusma == "dinle":
                    dy -= 1 + k // 8 % 2   # Dinlerken kulaklarını diker.
                if ad == "diyapazon" and self.konusma == "konus":
                    dx = k // 2 % 2
            for x, y, w, renk in kutular:
                cr.set_source_rgb(*renk)
                cr.rectangle(x + dx, y + dy, w, 1)
                cr.fill()
        return True

    # --- fare ---
    def bas(self, _, o):
        if o.button == 3:
            self.menu(o)
        elif o.button == 1 and o.type == Gdk.EventType.BUTTON_PRESS:
            self.tutulan = (o.x_root - self.x, o.y_root - self.y, o.x_root, o.y_root)
            self.suruklendi = False
        return True

    def surukle(self, _, o):
        if self.tutulan:
            dx, dy, bx, by = self.tutulan
            if abs(o.x_root - bx) + abs(o.y_root - by) > 6:
                self.suruklendi = True
            if self.suruklendi:
                self.x, self.y = o.x_root - dx, o.y_root - dy
        return True

    def birak(self, _, o):
        if o.button == 1 and self.tutulan:
            self.tutulan, self.hiz_y = None, 0.0
            m = Gdk.Display.get_default().get_monitor_at_point(int(o.x_root), int(o.y_root))
            self.monitor = m or self.monitor
            if not self.suruklendi:
                self.konus_ya_da_sus()
        return True

    def menu(self, o):
        m = Gtk.Menu()
        for yazi, is_ in (
            ("Sus" if self.konusma else "Konuş", self.konus_ya_da_sus),
            ("Olduğun yerde dur" if self.dolas else "Dolaş", self.dolas_degis),
            ("Gizle", self.gorunum_degis),
            ("Yazılı sohbeti aç", self.sohbet_ac),
            ("Hatırlatıcılar ve notlar", self.notlar_ac),
            ("Ses", None),
            ("Model", None),
            ("İzinler", None),
            ("API", None),
            ("Açılış", None),
            ("Kapat", self.kapat)):
            oge = self.acilis_ogesi() if yazi == "Açılış" else Gtk.MenuItem(label=yazi)
            if yazi == "Açılış":
                pass
            elif is_:
                oge.connect("activate", lambda _, f=is_: f())
            else:
                oge.set_submenu({"Ses": lambda: self.ses_menusu()[0], "Model": self.model_menusu,
                                 "İzinler": self.izin_menusu, "API": self.api_menusu}[yazi]())
            m.append(oge)
        m.show_all()
        self._menu = m
        m.popup_at_pointer(o)

    def ses_menusu(self):
        """Kadın ve erkek seslerinden birini seçtiren alt menü."""
        m, ogeler, grup = Gtk.Menu(), {}, None
        for kod, ad in SESLER:
            if kod == "M1":
                m.append(Gtk.SeparatorMenuItem())
            o = Gtk.RadioMenuItem.new_with_label_from_widget(grup, ad)
            grup = grup or o
            o.set_active(kod == AYAR["ses"])
            o.connect("toggled", lambda o, k=kod: o.get_active() and self.ses_sec(k))
            m.append(o)
            ogeler[kod] = o
        m.show_all()
        return m, ogeler

    def model_menusu(self):
        """Tini'nin düşünen modelini seçtiren alt menü. Listeyi sunucu verir."""
        m = Gtk.Menu()

        def ekle(yazi, is_=None):
            o = Gtk.MenuItem(label=yazi)
            o.set_sensitive(is_ is not None)
            if is_:
                o.connect("activate", lambda _: is_())
            m.append(o)
        d = self.modeller
        if not d:
            ekle("Modellere bakılıyor…")
            m.show_all()
            return m
        grup = None
        for z in d["liste"]:
            yazi = z["ad"] + (f" ({z['alt']})" if z["alt"] else "")
            if d["inen"] and d["inen"]["kod"] == z["kod"]:
                yazi += " · iniyor"
            elif not z["inmis"]:
                yazi += f" · {z['boy_yazi']} inecek"
            yazi += {"yavas": " · yavaş çalışır", "sigmaz": " · belleğine sığmaz"}.get(z["uygunluk"], "")
            o = Gtk.RadioMenuItem.new_with_label_from_widget(grup, yazi)
            grup = grup or o
            o.set_active(z["kod"] == d["secili"])
            o.set_sensitive(z["inmis"] or z["uygunluk"] != "sigmaz")
            o.connect("toggled", lambda o, k=z["kod"]: o.get_active() and self.model_isi("sec", k))
            m.append(o)
        if d["inen"]:
            m.append(Gtk.SeparatorMenuItem())
            ekle("İndirmeyi durdur", lambda: self.model_isi("durdur"))
        if silinecek := [z for z in d["liste"] if z["inmis"] and z["boy"] and z["kod"] != d["secili"]]:
            m.append(Gtk.SeparatorMenuItem())
            for z in silinecek:
                ekle(f"{z['ad']} modelini sil ({z['boy_yazi']} yer açılır)", lambda z=z: self.model_sil(z))
        if d["hata"]:
            m.append(Gtk.SeparatorMenuItem())
            ekle(d["hata"])
        m.show_all()
        return m

    def model_sil(self, z):
        p = Gtk.MessageDialog(message_type=Gtk.MessageType.QUESTION, text=f"{z['ad']} modeli silinsin mi?",
                              secondary_text=f"{z['boy_yazi']} yer açılır. Sonra yeniden indirebilirsin.")
        p.add_button("Vazgeç", Gtk.ResponseType.NO)
        p.add_button("Sil", Gtk.ResponseType.YES)
        p.set_default_response(Gtk.ResponseType.NO)
        p.set_keep_above(True)
        p.set_position(Gtk.WindowPosition.CENTER)

        def cevap(_, secim):
            p.destroy()
            if secim == Gtk.ResponseType.YES:
                self.model_isi("sil", z["kod"])
        p.connect("response", cevap)
        self.silme_penceresi = p
        p.present()

    def model_isi(self, is_, kod=""):
        self.model_no += 1

        def yap():
            try:
                with SUNUCU.open(urllib.request.Request(
                        ADRES + "/api/model", json.dumps({"is": is_, "kod": kod}).encode(),
                        {"Content-Type": "application/json"}), timeout=60) as y:
                    d, hata = json.load(y), ""
            except urllib.error.HTTPError as h:
                try:
                    d, hata = None, json.load(h)["hata"]
                except (ValueError, KeyError):
                    d, hata = None, "Olmadı. Tini'yi kapatıp yeniden aç."
            except (OSError, ValueError):
                d, hata = None, "Olmadı. Biraz sonra yeniden dene."
            GLib.idle_add(bitti, d, hata)

        def bitti(d, hata):
            self.model_no += 1
            if hata:
                self.modeller_geldi(self.modeller, zorla=True)  # Menüde seçili olan geri gelsin.
                return self.bilgi(hata, 9)
            self.modeller_geldi(d, zorla=True)
            z = next((z for z in d["liste"] if z["kod"] == kod), None)
            if is_ == "sec" and z and d["inen"] and d["inen"]["kod"] == kod:
                self.bilgi(f"{z['ad']} iniyor ({z['boy_yazi']}). İnince ona geçerim, o zamana kadar "
                           "eskisiyle konuşabiliriz.", 9)
            elif is_ == "sil" and z:
                self.bilgi(f"{z['ad']} modelini sildim.")
        threading.Thread(target=yap, daemon=True).start()

    def modeller_geldi(self, d, zorla=False):
        """Liste değiştiyse menüyü yeniler; model değişince ya da inemeyince haber verir."""
        def ozet(d):
            return d and (d["secili"], d["hata"], (d["inen"] or {}).get("kod"),
                          [(z["kod"], z["inmis"]) for z in d["liste"]])
        eski, self.modeller = self.modeller, d
        if self.tepsi:
            self.tepsi.modele_bak(zorla or ozet(eski) != ozet(d))
        if not eski or not d:
            return
        if d["secili"] != eski["secili"]:
            self.bilgi(f"Artık {zihinler.ad(d['secili'])} modelimle düşünüyorum.", 7)
        elif d["hata"] and d["hata"] != eski["hata"]:
            self.bilgi(d["hata"], 9)
        elif (eski.get("cizim") or {}).get("hal") == "iniyor" and d["cizim"]["hal"] != "iniyor":
            if soz := "Artık resim çizebilirim. Ne çizeyim?" if d["cizim"]["hal"] == "hazir" else d["cizim"]["hata"]:
                self.bilgi(soz, 9)

    def izin_menusu(self):
        """"Bir daha sorma" denen işler; birine tıklayınca o izin geri alınır."""
        m = Gtk.Menu()
        liste = izinler.oku()
        bilgi = Gtk.MenuItem(label="Tıkla, izni geri al:" if liste else "Hep izin verilen bir iş yok")
        bilgi.set_sensitive(False)
        m.append(bilgi)
        for k in liste:
            o = Gtk.MenuItem(label=k["metin"][:1].upper() + k["metin"][1:])
            o.connect("activate", lambda _, k=k: self.izin_kaldir(k))
            m.append(o)
        if len(liste) > 1:
            m.append(Gtk.SeparatorMenuItem())
            o = Gtk.MenuItem(label="Hepsini geri al")
            o.connect("activate", lambda _: self.izin_kaldir(None))
            m.append(o)
        m.show_all()
        return m

    def api_menusu(self):
        """Başka programların Tini'ye bağlanması için anahtar ve adres."""
        m = Gtk.Menu()
        for yazi, is_ in (("Anahtarı kopyala", self.anahtari_kopyala),
                          ("Adresi kopyala", self.adresi_kopyala),
                          ("Yeni anahtar üret", self.anahtari_yenile)):
            o = Gtk.MenuItem(label=yazi)
            o.connect("activate", lambda _, f=is_: f())
            m.append(o)
        m.append(Gtk.SeparatorMenuItem())
        ag = Gtk.CheckMenuItem(label="Ağdaki cihazlar da bağlanabilsin")
        ag.set_active(anahtar.oku()["ag"])
        ag.connect("toggled", lambda o: self.ag_degis(o.get_active()))
        m.append(ag)
        m.show_all()
        return m

    def bilgi(self, metin, sure=6):
        """Konuşmuyorsa balonda kısa bir bilgi gösterir."""
        if self.konusma or not self.gorunur:
            return
        self.balon.goster(metin)
        GLib.timeout_add_seconds(sure, lambda: (self.balon.metin == metin and not self.konusma
                                                and self.balon.goster("")) and False)

    @staticmethod
    def panoya(metin):
        pano = Gtk.Clipboard.get(Gdk.SELECTION_CLIPBOARD)
        pano.set_text(metin, -1)
        pano.store()

    def anahtari_kopyala(self):
        self.panoya(anahtar.oku()["anahtar"])
        self.bilgi("API anahtarı kopyalandı. Kimseyle paylaşma.")

    def adresi_kopyala(self):
        self.panoya(anahtar.adres())
        self.bilgi("Adres kopyalandı: " + anahtar.adres())

    def anahtari_yenile(self):
        self.panoya(anahtar.yenile())
        self.bilgi("Yeni anahtar kopyalandı. Eskisi artık çalışmaz.")

    def ag_degis(self, acik):
        if acik == anahtar.oku()["ag"]:
            return
        anahtar.ag_ayarla(acik)
        self.bilgi(("Ağdaki cihazlar anahtarla bağlanabilecek." if acik else "API yalnızca bu bilgisayarda olacak.")
                   + " Bunun için beni kapatıp yeniden aç.", 9)

    def izin_kaldir(self, k):
        if k is None:
            izinler.yaz([])
        else:
            izinler.kaldir(k["arac"], k["anahtar"])
        if self.tepsi:
            self.tepsi.izinlere_bak()

    def ses_sec(self, kod):
        if kod == AYAR["ses"]:
            return
        AYAR["ses"] = kod
        secimler.yaz(ses=kod)
        self.tepsiyi_yenile()
        ses = getattr(self, "ses", None)
        if ses is None:
            return  # Ses henüz açılmadı; açılınca bu sesi kullanır.

        def dene():
            ses.tarz = ses.agiz.get_voice_style(kod)
            if self.konusma is None:  # Sohbetin ortasında örnek okumaz.
                ornek = "Merhaba @ISIM@, sesim artık böyle."
                wav = ses.seslendir(ornek)
                self.iptal.clear()
                self.durum("konus", ornek)
                ses.cal(wav, self.iptal)
                self.durum(None)
        threading.Thread(target=dene, daemon=True).start()

    def tepsiyi_yenile(self):
        if self.tepsi:
            self.tepsi.yenile()

    def dolas_degis(self):
        self.dolas = not self.dolas
        self.tepsiyi_yenile()

    def gorunum_degis(self):
        """Maskotu ekrandan kaldırır ya da geri getirir; tepsi simgesi kalır."""
        self.gorunur = not self.gorunur
        if self.gorunur:
            self.p.show()
            if self.balon.metin:
                self.balon.p.show()
        else:
            self.p.hide()
            self.balon.p.hide()
        self.tepsiyi_yenile()

    @staticmethod
    def sohbet_ac():
        subprocess.Popen([str(KOK / "tini"), "pencere"])

    @staticmethod
    def notlar_ac():
        subprocess.Popen([str(KOK / "tini"), "notlar"])

    @staticmethod
    def acilis_ogesi():
        o = Gtk.CheckMenuItem(label="Bilgisayar açılınca başla")
        o.set_active(acilis.acik_mi())
        o.connect("toggled", lambda o: acilis.ayarla(o.get_active()))
        return o

    def kisayol(self):
        """Klavye kısayolu: "tini konus" bu sürece SIGUSR1 yollar."""
        if not self.gorunur:
            self.gorunum_degis()
        self.konus_ya_da_sus()
        return True

    def kapat(self):
        self.iptal.set()
        try:
            SUNUCU.open(urllib.request.Request(
                ADRES + "/api/kapat", b"{}", {"Content-Type": "application/json"}), timeout=3)
        except OSError:
            pass
        Gtk.main_quit()

    def motor_bak(self):
        no = self.model_no

        def bak():
            try:
                with SUNUCU.open(ADRES + "/api/modeller", timeout=10) as y:
                    d = json.load(y)
                self.kopuk = 0
                GLib.idle_add(lambda: self.modeller_geldi(d) if no == self.model_no else None)
            except (urllib.error.HTTPError, ValueError):
                self.kopuk = 0  # Sunucu açık ama eski sürüm; Tini yeniden açılınca düzelir.
            except OSError:
                self.kopuk += 1
                if self.kopuk >= 2:   # Yazılı sohbetteki Kapat maskotu da kapatır.
                    GLib.idle_add(Gtk.main_quit)
        threading.Thread(target=bak, daemon=True).start()
        return True

    def calana_bak(self):
        """Zamanı gelen hatırlatıcıları sunucudan alır; sesle söylemek için sıraya koyar."""
        if not hasattr(self, "ses"):
            return True  # Ses açılınca söylenir; masaüstü bildirimi zaten çıktı.

        def bak():
            try:
                with SUNUCU.open(ADRES + "/api/calan", timeout=5) as y:
                    gelen = json.load(y)
            except (OSError, ValueError):
                return
            for k in gelen:
                if k["no"] not in self.soylenen:
                    self.soylenen.add(k["no"])
                    self.tetik.put(k)
        threading.Thread(target=bak, daemon=True).start()
        return True

    def soyle(self, k):
        """Hatırlatıcıyı söyler. Alarm, tıklanana kadar bir dakika çalar."""
        from ses import okunur
        self.iptal.clear()
        self.durum("konus", k["metin"])
        zil, bitis = self.ses.zil(), time.time() + (60 if k["alarm"] else 0)
        self.ses.cal(zil, self.iptal)
        self.ses.cal(self.ses.seslendir(okunur(k["metin"])), self.iptal)
        while time.time() < bitis and not self.iptal.is_set():
            self.ses.cal(zil, self.iptal)

    # --- konuşma ---
    def konus_ya_da_sus(self):
        if self.konusma == "hazirlik":
            return
        if self.konusma:
            self.iptal.set()
        else:
            self.iptal.clear()
            self.tetik.put(True)

    def durum(self, hal, metin=""):
        def uygula():
            self.konusma = hal
            self.balon.goster(metin if self.gorunur else "")
            self.tepsiyi_yenile()
        GLib.idle_add(uygula)

    def ses_dongusu(self):
        self.durum("hazirlik", "Uyanıyorum…")
        try:
            from ses import Ses
            self.ses = Ses(AYAR)
        except Exception as h:
            print("Ses açılamadı:", repr(h), file=sys.stderr, flush=True)
            return self.durum("hazirlik", "Sesim açılmadı. Sağ tıklayıp yazılı sohbeti açabilirsin.")
        self.durum(None, "Merhaba @ISIM@! Konuşmak için bana tıkla.")
        GLib.timeout_add_seconds(7, lambda: (not self.konusma and self.balon.goster("")) and False)
        while True:
            tetik = self.tetik.get()
            try:
                if isinstance(tetik, dict):
                    self.soyle(tetik)
                else:
                    self.sohbet_et()
                self.durum(None)
            except Exception as h:
                print("Sohbet hatası:", repr(h), file=sys.stderr, flush=True)
                self.durum(None, str(h) if "Mikrofon" in str(h) else "Cevap alamadım. Tekrar tıklayıp dene.")
            # Bu sırada basılan "konuş"lar unutulur, zamanı gelen hatırlatıcılar unutulmaz.
            bekleyen = [self.tetik.get_nowait() for _ in range(self.tetik.qsize())]
            for t in bekleyen:
                if isinstance(t, dict):
                    self.tetik.put(t)

    def sohbet_et(self):
        """Sen susana kadar karşılıklı konuşur; sessizlikte mikrofonu kapatır."""
        while not self.iptal.is_set():
            self.durum("dinle", "Dinliyorum…")
            dizi = self.ses.dinle(self.iptal)
            if dizi is None:
                return
            self.durum("dusun", "Düşünüyorum…")
            soz = self.ses.yaziya_cevir(dizi)
            if not soz:
                continue
            self.durum("dusun", "“" + soz + "”")
            self.cevapla(soz)

    def onay_sor(self, istek):
        p = self.izin_p = onay_penceresi(istek["metin"], istek.get("hep"))

        def cevap(_, secim):
            self.izin_kapat(p)
            cevap = {Gtk.ResponseType.YES: "evet", Gtk.ResponseType.ACCEPT: "hep"}.get(secim, "hayir")
            veri = json.dumps({"no": istek["no"], "cevap": cevap}).encode()
            threading.Thread(target=lambda: SUNUCU.open(urllib.request.Request(
                ADRES + "/api/onay", veri, {"Content-Type": "application/json"}), timeout=5).close(),
                daemon=True).start()
        p.connect("response", cevap)
        GLib.timeout_add_seconds(88, self.izin_kapat, p)
        p.show()
        p.present()

    def izin_kapat(self, p=None):
        """İzin penceresini kapatır. p verilirse yalnızca hâlâ o açıksa."""
        if self.izin_p and p in (None, self.izin_p):
            self.izin_p.destroy()
            self.izin_p = None
        return False

    def cevapla(self, soz):
        from ses import cumleler, okunur
        kuyruk, hata = queue.Queue(), []

        def uret():
            try:
                for c in cumleler(ADRES, soz, self.iptal):
                    if isinstance(c, dict):
                        kuyruk.put(c)
                    elif temiz := okunur(c):
                        kuyruk.put((c, self.ses.seslendir(temiz)))
            except Exception as h:
                hata.append(h)
            kuyruk.put(None)
        threading.Thread(target=uret, daemon=True).start()
        konustu = False
        while (parca := kuyruk.get()) is not None:
            if self.iptal.is_set():
                continue
            if isinstance(parca, dict):
                if parca["olay"] == "arac":
                    self.durum("dusun", parca["metin"] + "…")
                elif parca["olay"] == "onay":
                    self.durum("dusun", "Bunun için iznin lazım.")
                    GLib.idle_add(self.onay_sor, parca)
                continue
            konustu = True
            self.durum("konus", parca[0])
            self.ses.cal(parca[1], self.iptal)
        GLib.idle_add(self.izin_kapat)  # "Sus" dendiyse soru da ekranda kalmasın.
        if konustu:
            self.mutlu_sonu = time.time() + 1
        if hata:
            raise hata[0]


def onay_penceresi(metin, hep=None):
    """İzin penceresi. Uzun komut ve dosyalar kesilmez, kaydırılır; düğmeler hep ekranda kalır."""
    soru, _, ayrinti = metin.partition("\n\n")
    p = Gtk.MessageDialog(message_type=Gtk.MessageType.QUESTION, text="Tini izin istiyor", secondary_text=soru)
    if ayrinti:
        yazi = Gtk.TextView(editable=False, cursor_visible=False, monospace=True, wrap_mode=Gtk.WrapMode.WORD_CHAR,
                            left_margin=8, right_margin=8, top_margin=8, bottom_margin=8)
        yazi.get_buffer().set_text(ayrinti)
        satir = sum(1 + len(s) // 55 for s in ayrinti.split("\n"))  # Yaklaşık; fazlası kaydırılır.
        kutu = Gtk.ScrolledWindow(hscrollbar_policy=Gtk.PolicyType.NEVER, overlay_scrolling=False,
                                  shadow_type=Gtk.ShadowType.IN,
                                  min_content_width=440, min_content_height=min(280, 36 + 19 * satir))
        kutu.add(yazi)
        kutu.show_all()
        p.get_message_area().pack_start(kutu, True, True, 0)
    if hep:
        ek = Gtk.Label(label=f"«Evet, bir daha sorma» dersen {hep} için bir daha sormam.", wrap=True,
                       max_width_chars=60, xalign=0, visible=True)
        p.get_message_area().pack_start(ek, False, False, 0)
    hayir = p.add_button("Hayır", Gtk.ResponseType.NO)
    if hep:
        p.add_button("Evet, bir daha sorma", Gtk.ResponseType.ACCEPT)
    p.add_button("Evet", Gtk.ResponseType.YES)
    p.set_default_response(Gtk.ResponseType.NO)
    hayir.grab_focus()
    p.set_keep_above(True)
    p.set_position(Gtk.WindowPosition.CENTER)
    return p


def main():
    kilit = open(KOK / ".maskot.kilit", "a+")
    try:
        fcntl.flock(kilit, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        return  # Tini zaten ekranda.
    kilit.truncate(0)  # Eski süreç numarası kalmasın.
    Maskot()
    kilit.write(str(os.getpid()))  # "tini konus" bu sürece haber verir.
    kilit.flush()
    Gtk.main()


if __name__ == "__main__":
    main()
