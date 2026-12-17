#!/usr/bin/env python3
"""Draws the figures of the solver documents, in English and Portuguese, from the shared example points.

Run from anywhere: python3 geocoder-solvers/diagrams/generate.py
Figures of random methods are illustrations: they follow the same rules as the Kotlin code, with their own draws.
"""
import math
import pathlib
import random

ROOT = pathlib.Path(__file__).resolve().parent.parent
POINTS = [(0, 0), (6, 2), (2, 7), (7, 8), (4, 4), (60, 40)]
NEAR = POINTS[:5]
NAMES = "ABCDEF"
SCALE, X0, X1, Y0, Y1 = 30, -6, 16, -5, 14
W, H, TOP = (X1 - X0) * SCALE, (Y1 - Y0) * SCALE, 40
BLUE, RED, ORANGE, GREEN, GREY, INK = "#1f6feb", "#d1242f", "#bc4c00", "#1a7f37", "#8c959f", "#1f2328"


def median(values):
    s = sorted(values)
    m = len(s) // 2
    return s[m] if len(s) % 2 else (s[m - 1] + s[m]) / 2


def dist(a, b):
    return math.hypot(a[0] - b[0], a[1] - b[1])


def mean(points, weights=None):
    weights = weights or [1] * len(points)
    total = sum(weights)
    return tuple(sum(w * p[i] for p, w in zip(points, weights)) / total for i in (0, 1))


MEDIAN_POINT = (median([p[0] for p in POINTS]), median([p[1] for p in POINTS]))
SIGMA = median([dist(p, MEDIAN_POINT) for p in POINTS]) / 1.177


def geometric_median(points):
    p = mean(points)
    for _ in range(200):
        p = mean(points, [1 / max(dist(q, p), 1e-9) for q in points])
    return p


def score(place):
    return sum(math.log(1 + (dist(place, p) / SIGMA) ** 2) for p in POINTS)


def sx(x):
    return (x - X0) * SCALE


def sy(y):
    return TOP + (Y1 - y) * SCALE


def circle(p, radius_px, fill="none", stroke="none", width=1.5, dash="", opacity=1):
    extra = f' stroke-dasharray="{dash}"' if dash else ""
    return (f'<circle cx="{sx(p[0]):.1f}" cy="{sy(p[1]):.1f}" r="{radius_px:.1f}" fill="{fill}" stroke="{stroke}" '
            f'stroke-width="{width}" opacity="{opacity}"{extra}/>')


def ring(p, metres, colour, dash="6 4"):
    return circle(p, metres * SCALE, stroke=colour, dash=dash)


def line(a, b, colour, width=1.2, opacity=1, dash=""):
    extra = f' stroke-dasharray="{dash}"' if dash else ""
    return (f'<line x1="{sx(a[0]):.1f}" y1="{sy(a[1]):.1f}" x2="{sx(b[0]):.1f}" y2="{sy(b[1]):.1f}" '
            f'stroke="{colour}" stroke-width="{width}" opacity="{opacity}"{extra}/>')


def text(x_px, y_px, content, size=13, colour=INK, anchor="start"):
    content = content.replace("&", "&amp;").replace("<", "&lt;")
    return f'<text x="{x_px:.1f}" y="{y_px:.1f}" font-size="{size}" fill="{colour}" text-anchor="{anchor}">{content}</text>'


def label(p, content, colour=INK, dx=8, dy=-8):
    return text(sx(p[0]) + dx, sy(p[1]) + dy, content, colour=colour)


def cross(p, colour):
    x, y = sx(p[0]), sy(p[1])
    return f'<path d="M{x-7:.1f} {y-7:.1f}L{x+7:.1f} {y+7:.1f}M{x-7:.1f} {y+7:.1f}L{x+7:.1f} {y-7:.1f}" stroke="{colour}" stroke-width="3"/>'


def data_points(outlier_label, colours=None):
    out = []
    for i, p in enumerate(NEAR):
        out.append(circle(p, 6, fill=(colours or [BLUE] * 6)[i], stroke="white"))
        out.append(label(p, NAMES[i], dy=18 if NAMES[i] == "E" else -8))
    edge = (13.6, 12.6)
    out.append(line((12.4, 11.6), edge, RED, 2))
    out.append(circle(edge, 6, fill=RED, stroke="white"))
    out.append(text(sx(15.8), sy(13.3), outlier_label, colour=RED, anchor="end"))
    return out


def svg(title, body, legend):
    height = TOP + H + 20 * len(legend) + 16
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {height}" width="{W}" height="{height}" '
           f'font-family="sans-serif" role="img" aria-label="{title}">',
           f'<rect width="{W}" height="{height}" fill="white"/>',
           f'<clipPath id="area"><rect x="0" y="{TOP}" width="{W}" height="{H}"/></clipPath>',
           text(12, 26, title, 16),
           f'<g clip-path="url(#area)">', *body, '</g>',
           f'<rect x="0.5" y="{TOP}" width="{W-1}" height="{H}" fill="none" stroke="{GREY}"/>',
           line((X0 + 1, Y0 + 1), (X0 + 6, Y0 + 1), INK, 3),
           text(sx(X0 + 3.5), sy(Y0 + 1) - 8, "5 m", anchor="middle")]
    out += [text(12, TOP + H + 22 + 20 * i, row) for i, row in enumerate(legend)]
    return "\n".join(out + ["</svg>"]) + "\n"


def num(value, pt, digits=1):
    s = f"{value:.{digits}f}"
    return s.replace(".", ",") if pt else s


def ransac(pt):
    t, winner, loser = 3 * SIGMA, POINTS[4], (13.6, 12.6)
    centre = mean(NEAR)
    body = [ring(winner, t, GREEN), ring(loser, t, RED), *data_points("F (60, 40)"), cross(centre, ORANGE)]
    return ("RANSAC: votos de cada candidato" if pt else "RANSAC: votes for each candidate"), body, [
        (f"Círculo verde: alcance t = {num(t, pt)} m em volta do candidato E, que recebe 5 votos." if pt else
         f"Green circle: reach t = {num(t, pt)} m around candidate E, which gets 5 votes."),
        ("Círculo vermelho: o candidato F recebe só o próprio voto." if pt else
         "Red circle: candidate F gets only its own vote."),
        ("X laranja: a resposta, a média dos 5 votantes." if pt else "Orange X: the answer, the mean of the 5 voters.")]


def dbscan(pt):
    fourth = [sorted(dist(p, q) for q in POINTS)[4] for p in POINTS]
    eps = max(1.0, 1.5 * median(fourth))
    core = [sum(dist(p, q) <= eps for q in POINTS) >= 4 for p in POINTS]
    assert all(core[:5]) and not core[5]
    body = [circle(POINTS[4], eps * SCALE, fill=GREEN, opacity=0.08), ring(POINTS[4], eps, GREEN)]
    body += [*data_points("F (60, 40)"), cross(mean(NEAR), ORANGE)]
    return ("DBSCAN: vizinhanças que formam o grupo" if pt else "DBSCAN: neighbourhoods that form the group"), body, [
        (f"Círculo: os vizinhos de E, a até ε = {num(eps, pt)} m. De A a E, todos têm 4 vizinhos ou mais." if pt else
         f"Circle: the neighbours of E, within ε = {num(eps, pt)} m. A to E all have 4 neighbours or more."),
        ("A até E formam um grupo; F não tem vizinhos e é ruído (vermelho)." if pt else
         "A to E form one group; F has no neighbours and is noise (red)."),
        ("X laranja: a resposta, a média do grupo." if pt else "Orange X: the answer, the mean of the group.")]


def geomedian(pt):
    answer, average = geometric_median(POINTS), mean(POINTS)
    body = [line(answer, p, GREY) for p in POINTS]
    body += [*data_points("F (60, 40)"), cross(average, RED), label(average, "média" if pt else "mean", RED, 10, 16),
             cross(answer, ORANGE)]
    return ("GeoMedian: a menor soma de distâncias" if pt else "GeoMedian: the smallest sum of distances"), body, [
        ("Linhas cinzas: as distâncias somadas." if pt else "Grey lines: the distances being added up."),
        ("X laranja: a mediana geométrica, onde a soma é a menor." if pt else
         "Orange X: the geometric median, where the sum is smallest."),
        ("X vermelho: a média, arrastada pelo ponto errado F." if pt else
         "Red X: the mean, dragged away by the wrong point F.")]


def gmm(pt):
    centre = mean(NEAR)
    body = [ring(centre, SIGMA, GREEN, ""), ring(centre, 2 * SIGMA, GREEN), ring(centre, 3 * SIGMA, GREEN, "2 4"),
            *data_points("F (60, 40)"), cross(centre, ORANGE)]
    return ("GMM: um sino no grupo, ruído no resto" if pt else "GMM: a bell on the group, noise elsewhere"), body, [
        (f"Anéis: 1, 2 e 3 vezes σ (o erro normal; no primeiro chute, {num(SIGMA, pt)} m)." if pt else
         f"Rings: 1, 2 and 3 times σ (the normal error; {num(SIGMA, pt)} m in the first guess)."),
        ("Pontos azuis: chance alta de serem bons. Ponto vermelho: chance quase zero." if pt else
         "Blue points: high chance of being good. Red point: almost no chance."),
        ("X laranja: o centro do sino, a resposta." if pt else "Orange X: the centre of the bell, the answer.")]


def kde_width():
    spreads = []
    for axis in (0, 1):
        s = sorted(p[axis] for p in POINTS)
        m = sum(s) / len(s)
        std = math.sqrt(sum((v - m) ** 2 for v in s) / (len(s) - 1))

        def quantile(q):
            pos = (len(s) - 1) * q
            lo = int(pos)
            hi = min(lo + 1, len(s) - 1)
            return s[lo] + (pos - lo) * (s[hi] - s[lo])

        spreads.append(min(std, (quantile(0.75) - quantile(0.25)) / 1.34))
    return max(0.5, sum(spreads) / 2 * len(POINTS) ** (-1 / 6))


def kde(pt):
    h = kde_width()

    def height(p):
        return sum(math.exp(-0.5 * (dist(p, q) / h) ** 2) for q in POINTS)

    cells = [(x + 0.25, y + 0.25) for x in [i / 2 for i in range(2 * X0, 2 * X1)] for y in [i / 2 for i in range(2 * Y0, 2 * Y1)]]
    peak = max(height(c) for c in cells)
    body = [f'<rect x="{sx(x-0.25):.1f}" y="{sy(y+0.25):.1f}" width="{SCALE/2}" height="{SCALE/2}" fill="{GREEN}" '
            f'opacity="{0.75 * height((x, y)) / peak:.2f}"/>' for x, y in cells if height((x, y)) / peak > 0.02]
    top = max(NEAR, key=height)
    for _ in range(100):
        top = mean(POINTS, [math.exp(-0.5 * (dist(top, q) / h) ** 2) for q in POINTS])
    body += [*data_points("F (60, 40)"), cross(top, ORANGE)]
    return ("KDE: a montanha formada pelos montinhos" if pt else "KDE: the mountain made of small piles"), body, [
        (f"Verde mais escuro = montanha mais alta. Largura de cada montinho: h = {num(h, pt)} m." if pt else
         f"Darker green = higher mountain. Width of each pile: h = {num(h, pt)} m."),
        ("X laranja: o topo mais alto, a resposta." if pt else "Orange X: the highest top, the answer."),
        ("F tem um montinho só dele, baixo, fora do desenho." if pt else
         "F has a low pile of its own, outside the drawing.")]


def markov(pt):
    rng = random.Random(7)
    wide = max(20.0, math.sqrt(sum(dist(p, mean(POINTS)) ** 2 for p in POINTS) / (2 * len(POINTS))))

    def log_likelihood(c):
        def bell(d, s):
            return math.exp(-d * d / (2 * s * s)) / (2 * math.pi * s * s)
        return sum(math.log(0.8 * bell(dist(c, p), SIGMA) + 0.2 * bell(dist(c, p), wide)) for p in POINTS)

    place, walk, kept = (-4.0, 11.0), [], []
    walk.append(place)
    for i in range(1500):
        new = (place[0] + rng.gauss(0, 1.5), place[1] + rng.gauss(0, 1.5))
        if math.log(rng.random()) < log_likelihood(new) - log_likelihood(place):
            place = new
        if i < 60:
            walk.append(place)
        else:
            kept.append(place)
    body = [circle(p, 2.2, fill=GREEN, opacity=0.25) for p in kept]
    body += [line(a, b, ORANGE, 1.5) for a, b in zip(walk, walk[1:])]
    body += [circle(walk[0], 5, fill=ORANGE), label(walk[0], "partida" if pt else "start", ORANGE),
             *data_points("F (60, 40)"), cross(mean(kept), ORANGE)]
    return ("Markov: o passeio até a região provável" if pt else "Markov: the walk to the likely region"), body, [
        ("Linha laranja: os primeiros 60 passos (aquecimento, jogados fora)." if pt else
         "Orange line: the first 60 steps (warm-up, thrown away)."),
        ("Pontinhos verdes: os lugares anotados depois; quanto mais juntos, mais provável." if pt else
         "Small green dots: places written down later; the denser, the more likely."),
        ("X laranja: a média deles, a resposta. Ilustração com σ fixo e um só passeio." if pt else
         "Orange X: their mean, the answer. Illustration with a fixed σ and a single walk.")]


def bootstrap(pt):
    rng = random.Random(7)
    estimates = [geometric_median([rng.choice(POINTS) for _ in POINTS]) for _ in range(200)]
    answer = (median([e[0] for e in estimates]), median([e[1] for e in estimates]))
    radius = sorted(dist(e, answer) for e in estimates)[189]
    body = [ring(answer, radius, GREEN)] + [circle(e, 3, fill=GREEN, opacity=0.35) for e in estimates]
    body += [*data_points("F (60, 40)"), cross(answer, ORANGE)]
    return ("Bootstrap: 200 respostas de 200 sorteios" if pt else "Bootstrap: 200 answers from 200 draws"), body, [
        ("Pontinhos verdes: a resposta de cada sorteio (alguns caem fora do desenho)." if pt else
         "Small green dots: the answer of each draw (a few fall outside the drawing)."),
        (f"Círculo verde: raio de {num(radius, pt)} m que contém 95% deles." if pt else
         f"Green circle: radius of {num(radius, pt)} m holding 95% of them."),
        ("X laranja: a resposta, a mediana dos 200." if pt else "Orange X: the answer, the median of the 200.")]


def pso(pt):
    rng = random.Random(7)
    places = [MEDIAN_POINT] + [tuple(v + rng.gauss(0, SIGMA) for v in rng.choice(NEAR)) for _ in range(29)]
    start, velocity, own = list(places), [(0.0, 0.0)] * 30, list(places)
    group = min(own, key=score)
    limit = max(SIGMA, (60 + 40) / 10)
    for _ in range(12):
        for i in range(30):
            velocity[i] = tuple(max(-limit, min(limit, 0.72 * velocity[i][a] + 1.49 * rng.random() * (own[i][a] - places[i][a])
                                                + 1.49 * rng.random() * (group[a] - places[i][a]))) for a in (0, 1))
            places[i] = tuple(places[i][a] + velocity[i][a] for a in (0, 1))
            if score(places[i]) < score(own[i]):
                own[i] = places[i]
                if score(places[i]) < score(group):
                    group = places[i]
    body = [circle(p, 4, stroke=GREY) for p in start] + [circle(p, 4, fill=GREEN, opacity=0.7) for p in places]
    body += [*data_points("F (60, 40)"), cross(group, ORANGE)]
    return ("Enxame: as 30 partículas se juntam" if pt else "Swarm: the 30 particles gather"), body, [
        ("Círculos vazios: onde as partículas começaram." if pt else "Empty circles: where the particles started."),
        ("Pontos verdes: onde estão depois de 12 das 120 rodadas." if pt else
         "Green dots: where they are after 12 of the 120 rounds."),
        ("X laranja: o melhor lugar do grupo." if pt else "Orange X: the best place of the group.")]


def annealing(pt):
    rng = random.Random(3)
    place, best = (-4.0, 11.0), (-4.0, 11.0)
    first, last = max(SIGMA, (60 + 40) / 4), SIGMA / 50
    hot, cold = [], []
    for j in range(1500):
        progress = j / 1500
        temperature, step = 2 * (0.001 / 2) ** progress, min(first, 4) * (last / min(first, 4)) ** progress
        new = (place[0] + rng.gauss(0, 1) * step, place[1] + rng.gauss(0, 1) * step)
        worse = score(new) - score(place)
        if worse <= 0 or rng.random() < math.exp(-worse / temperature):
            (hot if temperature > 0.2 else cold).append((place, new))
            place = new
            if score(place) < score(best):
                best = place
    body = [line(a, b, RED, 1, 0.3) for a, b in hot] + [line(a, b, BLUE, 1, 0.5) for a, b in cold]
    body += [*data_points("F (60, 40)"), cross(best, ORANGE)]
    return ("Recozimento: quente vagueia, frio se acomoda" if pt else "Annealing: hot wanders, cold settles"), body, [
        ("Linhas vermelhas: passos com temperatura acima de 0,2; aceitam piorar." if pt else
         "Red lines: steps with temperature above 0.2; they accept getting worse."),
        ("Linhas azuis: passos já frios, que só ajustam o lugar." if pt else
         "Blue lines: cold steps, which only fine-tune the place."),
        ("X laranja: o melhor lugar visto. Ilustração com um reinício e passo menor." if pt else
         "Orange X: the best place seen. Illustration with one restart and a smaller step.")]


def comparison(pt):
    answer = geometric_median(POINTS)
    average = mean(POINTS)
    body = [ring(mean(NEAR), 1, GREEN), *data_points("F (60, 40)"), cross(average, RED),
            label(average, "média simples" if pt else "plain mean", RED, 10, 16), cross(answer, ORANGE)]
    return ("Os pontos de exemplo" if pt else "The example points"), body, [
        (f"X vermelho: a média simples ({num(average[0], pt)}; {num(average[1], pt)}), estragada por F." if pt else
         f"Red X: the plain mean ({num(average[0], pt)}, {num(average[1], pt)}), ruined by F."),
        ("Círculo verde (raio 1 m): onde caem as respostas dos nove solvers." if pt else
         "Green circle (radius 1 m): where the answers of the nine solvers fall."),
        ("X laranja: a mediana geométrica, um deles." if pt else "Orange X: the geometric median, one of them.")]


FIGURES = {f.__name__: f for f in (gmm, ransac, geomedian, dbscan, kde, markov, bootstrap, pso, annealing)}

if __name__ == "__main__":
    for lang, pt in (("", False), (".pt-BR", True)):
        for name, figure in FIGURES.items():
            (ROOT / f"geocoder-{name}-solver" / f"figure{lang}.svg").write_text(svg(*figure(pt)), encoding="utf-8")
        (ROOT / "diagrams" / f"example{lang}.svg").write_text(svg(*comparison(pt)), encoding="utf-8")
    print("sigma", round(SIGMA, 2), "h", round(kde_width(), 2))
