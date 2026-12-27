#!/usr/bin/env python3
"""Builds docs/architecture/architecture.svg from the icons in ./icons.

Run:  python docs/architecture/build_diagram.py      (standard library only)
Icons are embedded as data URIs so the SVG is self-contained: GitHub blocks external files inside an <img> SVG.
To change the diagram, edit the layout below and run it again.
"""
import base64
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent
ICONS = HERE / "icons"
OUT = HERE / "architecture.svg"

# Brand colours of the single-colour Simple Icons logos. The aws-* icons already have theirs.
BRAND = {
    "angular": "#DD0031", "nginx": "#009639", "springboot": "#6DB33F", "apachekafka": "#231F20", "mysql": "#4479A1",
    "mongodb": "#47A248", "kubernetes": "#326CE5", "helm": "#0F1689", "argo": "#EF7B4D", "traefikproxy": "#24A1C1",
    "docker": "#2496ED", "terraform": "#844FBA", "github": "#181717", "githubactions": "#2088FF", "jenkins": "#D24939",
    "sonarqubeserver": "#126ED3", "trivy": "#1904DA", "prometheus": "#E6522C", "grafana": "#F46800",
    "discord": "#5865F2", "cloudinary": "#3448C5", "mailtrap": "#22D172",
}
INK, GREY, LINE = "#1f2328", "#57606a", "#44546a"
AWS, VPC, EKS, K8S = "#232F3E", "#8C4FFF", "#ED7100", "#326CE5"

parts = []
arrows = []         # drawn last, so that no box hides them
arrow_colors = set()


def add(s):
    parts.append(s)


def icon(name, x, y, size):
    svg = (ICONS / f"{name}.svg").read_text(encoding="utf-8")
    if name in BRAND:
        svg = svg.replace("<svg ", f'<svg fill="{BRAND[name]}" ', 1)
    uri = base64.b64encode(svg.encode("utf-8")).decode("ascii")
    add(f'<image href="data:image/svg+xml;base64,{uri}" x="{x}" y="{y}" width="{size}" height="{size}"/>')


def text(x, y, s, size=13, weight="400", fill=INK, anchor="start", out=None):
    (parts if out is None else out).append(
        f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{weight}" fill="{fill}" text-anchor="{anchor}">{escape(s)}</text>')


def box(x, y, w, h, stroke, fill="#ffffff", dash=None, rx=8, sw=2):
    d = f' stroke-dasharray="{dash}"' if dash else ""
    add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d}/>')


def group(x, y, w, h, stroke, fill, icon_name, title, dash=None):
    """A container box with its icon and title in the top-left corner."""
    box(x, y, w, h, stroke, fill, dash)
    icon(icon_name, x + 10, y + 7, 24)
    text(x + 42, y + 25, title, 15, "700", stroke)


def arrow(d, label=None, lx=0, ly=0, anchor="middle", color=LINE, dash=None):
    arrow_colors.add(color)
    ds = f' stroke-dasharray="{dash}"' if dash else ""
    arrows.append(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="2"{ds} marker-end="url(#a{color[1:]})"/>')
    if label:
        text(lx, ly, label, 13, "600", color, anchor, arrows)


def pill(cx, y, s, color):
    w = len(s) * 6.6 + 18
    add(f'<rect x="{cx - w / 2:.1f}" y="{y}" width="{w:.1f}" height="19" rx="9.5" fill="{color}" fill-opacity="0.12"/>')
    text(cx, y + 14, s, 11.5, "600", color, "middle")


def card(x, y, w, h, icons, title, facts, accent, badge=None):
    """Vertical card: logo(s), name, facts, and a badge saying who can reach it."""
    box(x, y, w, h, accent, rx=10)
    cx, size, gap = x + w / 2, 42, 12
    start = cx - (len(icons) * size + (len(icons) - 1) * gap) / 2
    for i, name in enumerate(icons):
        icon(name, start + i * (size + gap), y + 11, size)
    text(cx, y + 73, title, 15, "700", anchor="middle")
    for i, fact in enumerate(facts):
        text(cx, y + 93 + i * 17, fact, 12.5, "400", GREY, "middle")
    if badge:
        pill(cx, y + h - 25, badge, accent)


def row_card(x, y, w, h, icons, title, facts, accent, size=34):
    """Compact card: logo(s) and name on the first line, facts below."""
    box(x, y, w, h, accent, rx=10)
    for i, name in enumerate(icons):
        icon(name, x + 12 + i * (size + 8), y + 11, size)
    text(x + 12 + len(icons) * (size + 8) + 2, y + 34, title, 15, "700")
    for i, fact in enumerate(facts):
        text(x + 12, y + 65 + i * 17, fact, 12.5, "400", GREY)


W, H = 2040, 1540
text(40, 44, "Electronics Shop: architecture on AWS", 28, "700")
text(40, 70, "Terraform creates the cloud, Argo CD installs the shop from Git. The AWS part exists only during a demo, "
             "then one script destroys it. The same Helm chart runs on a local cluster.", 15, "400", GREY)

# ---- Nested boxes: AWS account > network > cluster > servers > namespaces -----------------------------------------
box(200, 92, 1560, 1112, AWS, "#fafbfc", rx=10)
icon("aws-cloud", 210, 100, 30)
text(250, 121, "AWS account  |  Region eu-north-1 (Stockholm)", 16, "700", AWS)
for x, name, label in ((1010, "aws-iam", "IAM: 3 roles, one per job"), (1262, "aws-s3", "S3: encrypted Terraform state"),
                       (1524, "aws-budgets", "Budget: $20, email alerts")):
    icon(name, x, 101, 28)
    text(x + 36, 120, label, 13, "400", GREY)

group(216, 140, 1528, 1048, VPC, "#ffffff", "aws-vpc", "VPC 10.0.0.0/16  |  2 public subnets, one per zone (eu-north-1a, eu-north-1b)")
group(350, 180, 1380, 994, EKS, "#fffaf5", "aws-eks", "Amazon EKS  |  Kubernetes 1.37  |  API reachable from the admin's address only")
group(366, 220, 1348, 940, "#b45309", "#ffffff", "aws-ec2", "Managed node group  |  2 EC2 servers m7i-flex.large (2 vCPU, 8 GB), one per zone", "6 4")
group(580, 262, 1118, 672, K8S, "#f5f8ff", "helm", "Namespace electronics-shop  |  one Helm chart, probes and memory limits on every pod", "6 4")

# ---- Request path -------------------------------------------------------------------------------------------------
icon("aws-user", 68, 334, 56)
text(96, 412, "Customer, admin", 15, "700", anchor="middle")
text(96, 431, "(web browser)", 13, "400", GREY, "middle")

icon("aws-load-balancer", 253, 334, 56)
text(281, 412, "Network", 14, "700", anchor="middle")
text(281, 429, "Load Balancer", 14, "700", anchor="middle")
text(281, 449, "firewall rule:", 12.5, "400", GREY, "middle")
text(281, 465, "allowed IPs only", 12.5, "400", GREY, "middle")

COL = [600, 826, 1052, 1278, 1504]      # the 5 columns of the shop
CW, CH, AY, BY, CY = 176, 172, 306, 556, 794
GREEN, BLUE = "#4d8f2b", "#1f6feb"

card(382, AY, 150, CH, ["traefikproxy"], "Traefik", ["Ingress controller", "HTTP only (no domain)", "namespace traefik"], "#1b7f99", "public entry")
card(COL[0], AY, CW, CH, ["nginx", "angular"], "Frontend", ["Angular 18 on nginx", "3 copies, non-root", "proxies /api/"], "#c4002b", "through Traefik")
card(COL[2], AY, CW, CH, ["springboot"], "API Gateway", ["Spring Cloud Gateway", "checks JWT and roles", "blocks internal paths"], GREEN, "through nginx only")
card(COL[4], AY, CW, CH, ["springboot"], "Eureka", ["service registry, :8761", "every service registers", "and finds the others"], GREEN, "internal only")

card(COL[0], BY, CW, CH, ["springboot"], "Auth  :8095", ["register, login", "signs the JWT (HS256)", "BCrypt passwords"], GREEN, "internal only")
card(COL[1], BY, CW, CH, ["springboot"], "Catalogue  :8082", ["stock per product", "all-or-nothing booking", "safe to retry"], GREEN, "internal only")
card(COL[2], BY, CW, CH, ["springboot"], "Commande  :8081", ["places the orders", "circuit breaker, 3 s", "releases stock on error"], GREEN, "internal only")
card(COL[3], BY, CW, CH, ["springboot"], "Produit  :8090", ["product list, prices", "image upload", "changes: admin only"], GREEN, "internal only")
card(COL[4], BY, CW, CH, ["springboot"], "Notification  :9081", ["reads the Kafka event", "emails the customer", "orders don't wait for it"], GREEN, "internal only")

row_card(COL[0], CY, 580, 122, ["mysql"], "MySQL 8.4  (StatefulSet)", ["3 databases: authDB, catalogueDB, service-commande", "Internal only, never exposed outside the cluster", "2 GB EBS disk that survives a restart of the pod"], "#3a6a8f")
row_card(COL[3], CY, CW, 122, ["mongodb"], "MongoDB 7", ["database ProduitsDB", "internal only", "2 GB EBS disk"], "#3a8a3a")
row_card(COL[4], CY, CW, 122, ["apachekafka"], "Kafka 3.8", ["KRaft, no ZooKeeper", "internal only", "2 GB EBS disk"], "#231F20")
for x in (COL[0] + 580, COL[3] + CW, COL[4] + CW):
    icon("aws-ebs", x - 36, CY + 88, 26)

row_card(382, 640, 182, 150, ["kubernetes"], "EKS add-ons", ["EBS CSI: creates the", "database disks", "VPC CNI: pod network", "CoreDNS: names"], K8S)

arrow("M128 362 H249", "HTTP :80", 164, 353)
arrow("M313 362 H380", "HTTP", 331, 353)
arrow("M532 392 H598", "HTTP", 556, 383)
arrow("M776 392 H1050", "/api/*  HTTP :8888", 913, 383)
arrow("M1228 392 H1502", "asks where the services are", 1365, 383, dash="5 4")
BUS = 512
arrow(f"M1140 {AY + CH} V{BUS} H688 V{BY - 2}", "/AUTH-SERVICE", 698, BY - 13, "start")
arrow(f"M914 {BUS} V{BY - 2}", "/SERVICE-CATALOGUE", 924, BY - 13, "start")
arrow(f"M1140 {BUS} V{BY - 2}", "/SERVICE-COMMANDE", 1150, BY - 13, "start")
arrow(f"M1140 {BUS} H1340 V{BY - 2}", "/PRODUIT", 1350, BY - 13, "start")
arrow("M1052 640 H1004", "stock", 1027, 631, color=BLUE)
arrow("M1228 640 H1276", "price", 1252, 631, color=BLUE)
arrow(f"M688 {BY + CH} V{CY - 2}", "JDBC :3306", 698, 765, "start")
arrow(f"M914 {BY + CH} V{CY - 2}", "JDBC :3306", 924, 765, "start")
arrow(f"M1100 {BY + CH} V{CY - 2}", "JDBC", 1092, 765, "end")
arrow(f"M1366 {BY + CH} V{CY - 2}", ":27017", 1358, 783, "end")
arrow(f"M1200 {BY + CH} V756 H1550 V{CY - 2}", "order event", 1378, 749, "start", color="#9a3412")
arrow(f"M1632 {CY} V{BY + CH + 2}", "event", 1640, 765, "start", color="#9a3412")

# ---- Outside AWS --------------------------------------------------------------------------------------------------
text(1938, 415, "OUTSIDE AWS", 13, "700", GREY, "middle")
card(1860, 430, 156, 128, ["cloudinary"], "Cloudinary", ["product images", "(only the URL is saved)"], "#3448C5")
card(1860, 590, 156, 128, ["mailtrap"], "Mailtrap", ["test inbox for the", "order emails"], "#13a357")
card(1860, 1012, 156, 128, ["discord"], "Discord", ["alerts: errors, slow,", "service down"], "#5865F2")
arrow(f"M1430 {BY} V528 H1858", "HTTPS", 1811, 519, color="#3448C5")
arrow("M1680 654 H1858", "SMTP :2525", 1811, 645, color="#13a357")

# ---- Platform namespaces ------------------------------------------------------------------------------------------
PY = 986
group(382, PY, 440, 160, "#c2562b", "#fff8f4", "argo", "Namespace argocd  |  Argo CD", "6 4")
for i, fact in enumerate(("Installs the shop, the monitoring and the logs", "Applies a merged change by itself (auto-sync, prune)",
                          "Undoes any change made by hand (self-heal)", "Roll back = revert the pull request")):
    text(402, PY + 58 + i * 23, fact, 14, "400", GREY)
group(846, PY, 852, 160, "#c2410c", "#fff9f5", "prometheus", "Namespace monitoring  |  installed by Argo CD, data kept 3 days", "6 4")
for i, (name, title, facts) in enumerate((
        ("prometheus", "Prometheus", ["metrics of every service", "and alert rules"]),
        ("grafana", "Grafana", ["shop dashboard as code:", "traffic, errors, orders"]),
        ("grafana", "Loki, Alloy", ["logs of every service,", "login tokens hidden"]),
        ("prometheus", "Alertmanager", ["groups the alerts and", "sends them"]))):
    row_card(860 + i * 208, PY + 44, 200, 100, [name], title, facts, "#d9691e", 30)
arrow(f"M480 {PY} V960 H640 V936", "deploys the Helm chart", 650, 966, "start", color="#c2562b")
arrow(f"M960 {PY} V936", "scrapes :9000 (internal port)", 970, 966, "start", color="#c2410c")
arrow(f"M1684 {PY + 94} H1858", "webhook", 1811, PY + 85, color="#5865F2")

# ---- Delivery pipeline --------------------------------------------------------------------------------------------
add('<line x1="40" y1="1232" x2="2000" y2="1232" stroke="#d0d7de" stroke-width="1"/>')
text(40, 1262, "DELIVERY PIPELINE", 14, "700", GREY)
SY, SH = 1326, 136


def step(x, w, icons, title, facts, accent):
    row_card(x, SY, w, SH, icons, title, facts, accent)


step(40, 280, ["terraform"], "Terraform  (laptop)", ["creates network, cluster, servers, roles", "state in S3, locked during a change", "no access keys: aws login with MFA", "destroyed by k8s/aws/down.sh"], "#844FBA")
step(400, 270, ["github"], "GitHub repository", ["code, Helm chart and Terraform", "main is protected: pull request only", "a pull request changes the image tag", "Dependabot updates"], "#181717")
step(790, 300, ["githubactions"], "GitHub Actions: CI", ["tests the changed services (Testcontainers)", "builds the frontend, looks for secrets", "checks Terraform, Helm and scripts", "one failure blocks the merge"], "#2088FF")
step(1200, 350, ["jenkins", "sonarqubeserver", "trivy"], "Jenkins  (laptop)", ["tests and coverage, SonarQube quality gate", "builds the Docker images", "Trivy: a critical vulnerability stops the delivery", "configured as code"], "#b83a2c")
step(1700, 290, ["docker"], "GHCR image registry", ["GitHub Container Registry", "8 images: 7 services and the frontend", "tag = commit, never reused", "non-root images"], "#1673b8")

arrow(f"M240 {SY} V1206", "terraform apply", 250, 1290, "start", color="#844FBA")
arrow(f"M560 {PY + 160} V{SY - 2}", "reads main every 60 s", 570, 1290, "start", color="#c2562b")
arrow(f"M670 {SY + 62} H788", "pull request", 729, SY + 53)
arrow(f"M535 {SY + SH} V1490 H1375 V{SY + SH + 2}", "merged code: Jenkins looks at main every 5 min", 955, 1482)
arrow(f"M1550 {SY + 62} H1698", "docker push", 1624, SY + 53, color="#1673b8")
arrow(f"M1730 {SY} V1296 H1640 V1162", "servers pull the images", 1628, 1290, "end", color="#1673b8")

text(40, 1524, "Icons: AWS Architecture Icons and Simple Icons. Logos belong to their owners. "
               "Regenerate with: python docs/architecture/build_diagram.py", 12, "400", "#6e7781")

markers = "".join(
    f'<marker id="a{c[1:]}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="13" markerHeight="13" '
    f'markerUnits="userSpaceOnUse" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="{c}"/></marker>' for c in sorted(arrow_colors))
svg = "\n".join([
    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" '
    'font-family="Segoe UI, Helvetica, Arial, sans-serif" role="img">',
    "<title>Electronics Shop: architecture on AWS</title>", f"<defs>{markers}</defs>",
    f'<rect width="{W}" height="{H}" fill="#ffffff"/>', *parts, *arrows, "</svg>", ""])
OUT.write_text(svg, encoding="utf-8", newline="\n")
print(f"wrote {OUT} ({OUT.stat().st_size // 1024} KB)")
