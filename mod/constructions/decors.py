"""Décors des menus : les scènes des croquis, réduites et limitées en couleurs pour rester légères. Usage : decors.py <dossier des scènes>."""
import os, sys
sys.dont_write_bytecode = True
ICI = os.path.dirname(os.path.abspath(__file__)); SRC = os.path.abspath(sys.argv[1])
from PIL import Image, ImageFilter
DEST = os.path.join(ICI, '../src/main/resources/assets/cabane/textures/decor'); os.makedirs(DEST, exist_ok=True)
def cadre(im, w, h, haut=.5):
    k = max(w / im.width, h / im.height); im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS); x = (im.width - w) // 2; y = round((im.height - h) * haut); return im.crop((x, y, x + w, y + h))
def poser(im, nom): im.convert('RGB').quantize(200, dither=0).save(os.path.join(DEST, nom + '.png'), optimize=True)
# bandeaux de page, 888 x 168 pour 444 x 84 à l'écran
for nom, src, haut in (('accueil', 's-nom', .55), ('boutique', 's-balade', .45), ('quetes', 's-launcher', .5), ('boss', 's-boss', .35), ('cryptes', 'c-entree', .45), ('duels', 's-duel', .42), ('lieux', 's-nom', .75), ('amis', 's-launcher', .75), ('parcelles', 'j-bucheron', .55), ('aide', 's-nom', .3), ('mineur', 'j-mineur', .5), ('bucheron', 'j-bucheron', .5), ('fermier', 'j-fermier', .5), ('chasseur', 'j-chasseur', .45), ('forgeron', 'j-forgeron', .5), ('runiste', 'j-runiste', .5)):
    poser(cadre(Image.open(f'{SRC}/{src}.webp').convert('RGB'), 888, 168, haut), 'b-' + nom)
# fond flou commun, et portraits
poser(cadre(Image.open(f'{SRC}/s-nom.webp').convert('RGB'), 640, 360).filter(ImageFilter.GaussianBlur(5)).point(lambda v: int(v * .38)), 'fond')
for nom in ('marchande', 'forgeron', 'capitaine', 'mage'): poser(cadre(Image.open(f'{SRC}/{nom}.webp').convert('RGB'), 296, 380, .3), 'p-' + nom)
for nom, src, haut in (('bete', 'bete', .45), ('reine', 'reine', .2), ('facile', 'c-hall', .5), ('normal', 'c-lave', .5), ('cauchemar', 'c-trone', .4)): poser(cadre(Image.open(f'{SRC}/{src}.webp').convert('RGB'), 284, 150, haut), 'c-' + nom)
os.chdir(os.path.join(ICI, 'croquis')); sys.path[:0] = ['..', '.']
import modeles3d as X
import numpy as np
f = X.materiaux.fond(568, 300, '#160b0a', '#3f1810', '#4a2018', lum='#c04a14'); m = X.persos.roi_os(); im, g = X.rendre(m, 568, 300, 9.2, 284, 420, ay=-28, ax=10, lueur=1.); X.materiaux.poser(f, im, g)
poser(Image.fromarray(np.clip(f, 0, 255).astype('uint8')).resize((284, 150), Image.LANCZOS), 'c-roi_os')
