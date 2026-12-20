#!/usr/bin/env python3
"""Extract mascot poses, launcher icon layers, and color tokens from design files.

Reads directly from design/lock_it_1 and design/lock_it_2 (untouched).
Writes:
  - core/designsystem/src/main/res/drawable-nodpi/mascot_<pose>.webp (7 poses, lossless RGBA)
  - app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.webp & ic_launcher_monochrome.webp
  - app/src/main/res/values/ic_launcher_background.xml
  - app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml & ic_launcher_round.xml
  - core/designsystem/src/main/kotlin/com/lockit/core/designsystem/theme/ColorTokens.kt
"""

from __future__ import annotations

import base64
import io
import re
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
D1 = ROOT / "design" / "lock_it_1" / "stitch_lock_it_android_ui"
D2 = ROOT / "design" / "lock_it_2" / "stitch_lock_it_android_ui"
DRAWABLES_DIR = ROOT / "core" / "designsystem" / "src" / "main" / "res" / "drawable-nodpi"
APP_RES_DIR = ROOT / "app" / "src" / "main" / "res"
TOKENS_OUT = (
    ROOT
    / "core"
    / "designsystem"
    / "src"
    / "main"
    / "kotlin"
    / "com"
    / "lockit"
    / "core"
    / "designsystem"
    / "theme"
    / "LockItColorTokens.kt"
)
DESIGN_SYSTEM_MD = D1 / "lock_it_material_you_design_system.md"

MAX_MASCOT_DIM = 560


def extract_b64_image(html_path: Path, index: int = 0) -> Image.Image:
    text = html_path.read_text(encoding="utf-8", errors="ignore")
    matches = re.findall(r"data:image/(?:png|jpeg|webp|jpg);base64,([A-Za-z0-9+/=]{100,})", text)
    if index >= len(matches):
        raise ValueError(f"Expected base64 image index {index} in {html_path}, found {len(matches)}")
    raw = base64.b64decode(matches[index])
    return Image.open(io.BytesIO(raw)).convert("RGBA")


def remove_stray_alpha_specks(img: Image.Image, min_component_pixels: int = 80) -> Image.Image:
    """Drop tiny disconnected alpha islands (e.g., stray 1-2px export specks)."""
    arr = np.array(img, dtype=np.uint8)
    alpha_mask = arr[:, :, 3] > 20
    h, w = alpha_mask.shape
    visited = np.zeros((h, w), dtype=bool)
    keep = np.zeros((h, w), dtype=bool)

    for y in range(h):
        for x in range(w):
            if not alpha_mask[y, x] or visited[y, x]:
                continue
            comp = []
            q = deque([(y, x)])
            visited[y, x] = True
            while q:
                cy, cx = q.popleft()
                comp.append((cy, cx))
                for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
                    if 0 <= ny < h and 0 <= nx < w and alpha_mask[ny, nx] and not visited[ny, nx]:
                        visited[ny, nx] = True
                        q.append((ny, nx))
            if len(comp) >= min_component_pixels:
                for cy, cx in comp:
                    keep[cy, cx] = True

    arr[~keep, 3] = 0
    # Zero RGB channels where fully transparent to improve lossless WebP compression
    arr[arr[:, :, 3] == 0, :3] = 0
    return Image.fromarray(arr, mode="RGBA")


def trim_and_resize(img: Image.Image, max_dim: int = MAX_MASCOT_DIM, pad: int = 8) -> Image.Image:
    alpha = img.split()[3]
    bbox = alpha.getbbox()
    if bbox:
        img = img.crop(bbox)
    w, h = img.size
    scale = min(1.0, (max_dim - 2 * pad) / max(w, h))
    if scale < 1.0:
        img = img.resize((max(1, round(w * scale)), max(1, round(h * scale))), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (img.width + 2 * pad, img.height + 2 * pad), (0, 0, 0, 0))
    canvas.alpha_composite(img, (pad, pad))
    return canvas


def clean_bottom_shadow_fringe(img: Image.Image) -> Image.Image:
    """Remove thin bright ground-shadow slivers attached to the bottom rim (e.g. stern)."""
    arr = np.array(img, dtype=np.uint8)
    h, w, _ = arr.shape
    bottom_start = int(h * 0.92)
    region = arr[bottom_start:, :, :]
    r, g, b, a = region[:, :, 0], region[:, :, 1], region[:, :, 2], region[:, :, 3]
    max_c = np.maximum(np.maximum(r, g), b).astype(np.int16)
    min_c = np.minimum(np.minimum(r, g), b).astype(np.int16)
    # Near-white low-saturation pixels touching bottom rows are leftover floor shadow matte
    is_matte = (a > 0) & (min_c > 185) & ((max_c - min_c) < 28)
    region[is_matte, 3] = 0
    arr[bottom_start:, :, :] = region
    arr[arr[:, :, 3] == 0, :3] = 0
    return Image.fromarray(arr, mode="RGBA")


def extract_mascot_poses() -> list[tuple[str, str, int]]:
    DRAWABLES_DIR.mkdir(parents=True, exist_ok=True)
    sources: list[tuple[str, str, Image.Image]] = [
        ("happy", "home_protected_light/code.html (base64[0])", extract_b64_image(D1 / "home_protected_light" / "code.html", 0)),
        ("sleepy", "home_paused_dark/code.html (base64[0])", extract_b64_image(D1 / "home_paused_dark" / "code.html", 0)),
        ("waving", "onboarding_welcome/code.html (base64[0])", extract_b64_image(D1 / "onboarding_welcome" / "code.html", 0)),
        ("celebrating", "home_celebrating_dark/images/image_1.png", Image.open(D2 / "home_celebrating_dark" / "images" / "image_1.png").convert("RGBA")),
        ("stern", "home_stern_dark/images/image_1.png", Image.open(D2 / "home_stern_dark" / "images" / "image_1.png").convert("RGBA")),
        ("thinking", "home_thinking_dark/images/image_1.png", Image.open(D2 / "home_thinking_dark" / "images" / "image_1.png").convert("RGBA")),
        ("peeking", "home_peeking_dark/images/image_1.png", Image.open(D2 / "home_peeking_dark" / "images" / "image_1.png").convert("RGBA")),
    ]

    results = []
    for pose, src_desc, raw_img in sources:
        cleaned = remove_stray_alpha_specks(raw_img, min_component_pixels=80)
        if pose == "stern":
            cleaned = clean_bottom_shadow_fringe(cleaned)
            cleaned = remove_stray_alpha_specks(cleaned, min_component_pixels=80)
        # Keep lossless WebP well under 200 KB per pose
        max_dim = MAX_MASCOT_DIM
        out_path = DRAWABLES_DIR / f"mascot_{pose}.webp"
        while True:
            final_img = trim_and_resize(cleaned, max_dim=max_dim, pad=6)
            arr = np.array(final_img, dtype=np.uint8)
            arr[arr[:, :, 3] == 0, :3] = 0
            final_img = Image.fromarray(arr, mode="RGBA")
            final_img.save(out_path, format="WEBP", lossless=True, quality=100, method=6)
            size_bytes = out_path.stat().st_size
            if size_bytes <= 195 * 1024 or max_dim <= 360:
                results.append((pose, src_desc, size_bytes))
                print(f"mascot_{pose}.webp: {final_img.size} {size_bytes // 1024} KB (from {src_desc})")
                break
            max_dim -= 40
    return results


def build_launcher_icon() -> str:
    """Build adaptive foreground, background color, and monochrome layers from icon tile."""
    tile_path = D1 / "mascot_pose_sheet_idle_storyboard" / "images" / "image_1.png"
    tile = Image.open(tile_path).convert("RGBA")
    arr = np.array(tile, dtype=np.float32)
    h, w, _ = arr.shape

    # Sample the inner rounded-square lavender background color (inside rounded square, away from mascot)
    bg_samples = np.concatenate([
        arr[200:260, 200:260, :3].reshape(-1, 3),
        arr[200:260, w - 260:w - 200, :3].reshape(-1, 3),
    ], axis=0)
    bg_rgb = np.median(bg_samples, axis=0)
    bg_hex = f"#{int(round(bg_rgb[0])):02X}{int(round(bg_rgb[1])):02X}{int(round(bg_rgb[2])):02X}"

    # Flood-fill from outer border through outer white + inner lavender background
    rgb = arr[:, :, :3]
    dist_inner = np.linalg.norm(rgb - bg_rgb, axis=2)
    outer_rgb = np.median(arr[0:20, 0:20, :3].reshape(-1, 3), axis=0)
    dist_outer = np.linalg.norm(rgb - outer_rgb, axis=2)
    # Pixels that are either outer margin, flat lavender card background,
    # or soft faint drop-shadow right next to the bottom-right of the globe
    is_bg_candidate = (dist_inner < 30.0) | (dist_outer < 30.0)

    # Also treat the flat horizontal edge below the cropped globe as background
    bg_mask = np.zeros((h, w), dtype=bool)
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            if is_bg_candidate[y, x] and not bg_mask[y, x]:
                bg_mask[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if is_bg_candidate[y, x] and not bg_mask[y, x]:
                bg_mask[y, x] = True
                q.append((y, x))

    while q:
        cy, cx = q.popleft()
        for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
            if 0 <= ny < h and 0 <= nx < w and not bg_mask[ny, nx] and is_bg_candidate[ny, nx]:
                bg_mask[ny, nx] = True
                q.append((ny, nx))

    alpha = (~bg_mask).astype(np.uint8) * 255
    # Slight smooth on mask edges to reduce stair-stepping
    alpha_img = Image.fromarray(alpha, mode="L").filter(ImageFilter.GaussianBlur(radius=0.8))
    fg_raw = tile.copy()
    fg_raw.putalpha(alpha_img)
    fg_raw = remove_stray_alpha_specks(fg_raw, min_component_pixels=200)

    # Crop tightly around mascot + globe
    bbox = fg_raw.split()[3].getbbox()
    fg_crop = fg_raw.crop(bbox)

    # Adaptive icon canvas: 432x432 px (108dp @ xxxhdpi)
    # Keep character comfortably inside the 66dp (264px) safe zone,
    # anchored slightly below center so the flat bottom edge of the globe sits cleanly
    # at the bottom edge of the adaptive icon frame (hidden behind circle/squircle/rounded-square masks).
    canvas_size = 432
    safe_target_w = 290
    scale = safe_target_w / fg_crop.width
    new_w = round(fg_crop.width * scale)
    new_h = round(fg_crop.height * scale)
    fg_resized = fg_crop.resize((new_w, new_h), Image.Resampling.LANCZOS)

    # Center horizontally, place cleanly inside safe zone
    fg_canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    px = (canvas_size - new_w) // 2
    py = canvas_size - new_h - 48
    # Actually ensure antenna tip stays well inside top safe zone (y >= 64)
    if py < 66:
        scale2 = (canvas_size - 66 - 48) / fg_crop.height
        new_w = round(fg_crop.width * scale2)
        new_h = round(fg_crop.height * scale2)
        fg_resized = fg_crop.resize((new_w, new_h), Image.Resampling.LANCZOS)
        px = (canvas_size - new_w) // 2
        py = canvas_size - new_h - 48
    fg_canvas.alpha_composite(fg_resized, (px, py))

    # Build crisp, symmetric monochrome icon: keep the full mascot + globe silhouette,
    # carve out a clean face oval matching the hood opening, then re-fill the dark eyes & mouth.
    fg_arr = np.array(fg_canvas, dtype=np.uint8)
    fg_alpha = fg_arr[:, :, 3].astype(np.float32) / 255.0
    rgb_f = fg_arr[:, :, :3].astype(np.float32)
    luma = 0.299 * rgb_f[:, :, 0] + 0.587 * rgb_f[:, :, 1] + 0.114 * rgb_f[:, :, 2]

    # Compute the horizontal center of the head band for symmetry
    mono_alpha = (fg_alpha > 0.35).astype(np.uint8) * 255
    mono_alpha_img = Image.fromarray(mono_alpha, mode="L")
    # Locate the actual dark eye pixels strictly inside the head band (avoiding dark ocean on globe)
    yy, _ = np.indices((canvas_size, canvas_size))
    eye_mask = (luma < 70) & (fg_alpha > 0.7) & (yy > 150) & (yy < 250)
    ys, xs = np.where(eye_mask)
    if len(xs) > 0:
        cx_face = int(round((xs.min() + xs.max()) / 2))
        cy_face = int(round((ys.min() + ys.max()) / 2))
        rx = int(round((xs.max() - xs.min()) * 0.62))
        ry = int(round((ys.max() - ys.min()) * 0.90))
        face_mask = Image.new("L", (canvas_size, canvas_size), 0)
        ImageDraw.Draw(face_mask).ellipse(
            (cx_face - rx, cy_face - ry, cx_face + rx, cy_face + ry),
            fill=255,
        )
        face_arr = np.array(face_mask, dtype=bool)
        m_arr = np.array(mono_alpha_img, dtype=np.uint8)
        m_arr[face_arr] = 0
        # Keep the crisp eyes & mouth solid inside the face opening
        m_arr[face_arr & (luma < 90) & (fg_alpha > 0.7)] = 255
        mono_alpha_img = Image.fromarray(m_arr, mode="L").filter(ImageFilter.GaussianBlur(radius=0.5))

    # Draw a subtle white/transparent separation along the upper globe contour (right under the hood)
    mono_arr = np.zeros((canvas_size, canvas_size, 4), dtype=np.uint8)
    mono_arr[:, :, 3] = np.array(mono_alpha_img, dtype=np.uint8)
    mono_canvas = Image.fromarray(mono_arr, mode="RGBA")

    # Zero RGB where transparent for compact WebP
    fg_arr[fg_arr[:, :, 3] == 0, :3] = 0
    fg_canvas = Image.fromarray(fg_arr, mode="RGBA")

    # Write adaptive icon mipmaps + XML
    mipmap_dir = APP_RES_DIR / "mipmap-xxxhdpi"
    anydpi_dir = APP_RES_DIR / "mipmap-anydpi-v26"
    values_dir = APP_RES_DIR / "values"
    mipmap_dir.mkdir(parents=True, exist_ok=True)
    anydpi_dir.mkdir(parents=True, exist_ok=True)
    values_dir.mkdir(parents=True, exist_ok=True)

    fg_canvas.save(mipmap_dir / "ic_launcher_foreground.webp", format="WEBP", lossless=True, quality=100, method=6)
    mono_canvas.save(mipmap_dir / "ic_launcher_monochrome.webp", format="WEBP", lossless=True, quality=100, method=6)

    # Also save legacy fallback PNG/WebP icon for API < 26 (minSdk is 26, but good practice for tools/store)
    legacy = Image.new("RGBA", (canvas_size, canvas_size), bg_rgb_tuple(bg_hex))
    legacy.alpha_composite(fg_canvas)
    legacy_192 = legacy.resize((192, 192), Image.Resampling.LANCZOS)
    legacy_192.save(mipmap_dir / "ic_launcher.webp", format="WEBP", lossless=True, quality=100, method=6)

    (values_dir / "ic_launcher_background.xml").write_text(
        f'<?xml version="1.0" encoding="utf-8"?>\n'
        f'<resources>\n'
        f'    <color name="ic_launcher_background">{bg_hex}</color>\n'
        f'</resources>\n',
        encoding="utf-8",
    )

    adaptive_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />\n'
        '</adaptive-icon>\n'
    )
    (anydpi_dir / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (anydpi_dir / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

    # Save preview sheet (circle, squircle-like rounded rect, monochrome dark/light)
    preview = Image.new("RGBA", (4 * 220, 260), (240, 240, 245, 255))
    draw = ImageDraw.Draw(preview)
    for i, label in enumerate(["Circle", "Rounded", "Mono Light", "Mono Dark"]):
        ox = i * 220 + 22
        oy = 40
        sz = 176
        if label == "Circle":
            mask = Image.new("L", (sz, sz), 0)
            ImageDraw.Draw(mask).ellipse((0, 0, sz - 1, sz - 1), fill=255)
            preview.paste(legacy.resize((sz, sz), Image.Resampling.LANCZOS), (ox, oy), mask)
        elif label == "Rounded":
            mask = Image.new("L", (sz, sz), 0)
            ImageDraw.Draw(mask).rounded_rectangle((0, 0, sz - 1, sz - 1), radius=42, fill=255)
            preview.paste(legacy.resize((sz, sz), Image.Resampling.LANCZOS), (ox, oy), mask)
        elif label == "Mono Light":
            bg_c = (232, 224, 255, 255)
            fg_c = (94, 59, 219, 255)
            tile_m = Image.new("RGBA", (sz, sz), bg_c)
            m_alpha = mono_canvas.resize((sz, sz), Image.Resampling.LANCZOS).split()[3]
            tile_m.paste(Image.new("RGBA", (sz, sz), fg_c), (0, 0), m_alpha)
            mask = Image.new("L", (sz, sz), 0)
            ImageDraw.Draw(mask).ellipse((0, 0, sz - 1, sz - 1), fill=255)
            preview.paste(tile_m, (ox, oy), mask)
        else:
            bg_c = (43, 35, 74, 255)
            fg_c = (202, 190, 255, 255)
            tile_m = Image.new("RGBA", (sz, sz), bg_c)
            m_alpha = mono_canvas.resize((sz, sz), Image.Resampling.LANCZOS).split()[3]
            tile_m.paste(Image.new("RGBA", (sz, sz), fg_c), (0, 0), m_alpha)
            mask = Image.new("L", (sz, sz), 0)
            ImageDraw.Draw(mask).ellipse((0, 0, sz - 1, sz - 1), fill=255)
            preview.paste(tile_m, (ox, oy), mask)
        draw.text((ox + 10, 12), label, fill=(20, 20, 30, 255))
    preview.convert("RGB").save("/tmp/verify_launcher_icon.png")

    print(f"ic_launcher_background: {bg_hex}")
    print(f"ic_launcher_foreground.webp: {(mipmap_dir / 'ic_launcher_foreground.webp').stat().st_size // 1024} KB")
    print(f"ic_launcher_monochrome.webp: {(mipmap_dir / 'ic_launcher_monochrome.webp').stat().st_size // 1024} KB")
    return bg_hex


def bg_rgb_tuple(hex_color: str) -> tuple[int, int, int, int]:
    h = hex_color.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def to_camel(kebab: str) -> str:
    parts = kebab.split("-")
    return parts[0] + "".join(p.capitalize() for p in parts[1:])


def parse_color_tokens(md_path: Path) -> tuple[dict[str, str], dict[str, str], dict[str, str]]:
    text = md_path.read_text(encoding="utf-8")
    m = re.search(r"```yaml\s*\ncolors:\s*\n(.*?)```", text, re.DOTALL)
    if not m:
        raise ValueError(f"Could not find colors yaml block in {md_path}")
    block = m.group(1)
    amoled: dict[str, str] = {}
    light: dict[str, str] = {}
    dark: dict[str, str] = {}
    section = "root"
    for raw_line in block.splitlines():
        if not raw_line.strip():
            continue
        indent = len(raw_line) - len(raw_line.lstrip(" "))
        line = raw_line.strip()
        if line == "light:":
            section = "light"
            continue
        if line == "dark:":
            section = "dark"
            continue
        km = re.match(r'^([a-z0-9-]+):\s*"(#[0-9A-Fa-f]{6})"$', line)
        if not km:
            continue
        key, val = km.group(1), km.group(2).upper()
        if indent == 2 and key.startswith("amoled-"):
            amoled[key.removeprefix("amoled-")] = val
        elif section == "light":
            light[key] = val
        elif section == "dark":
            dark[key] = val
    return light, dark, amoled


def write_color_tokens_kt(light: dict[str, str], dark: dict[str, str], amoled: dict[str, str]) -> None:
    TOKENS_OUT.parent.mkdir(parents=True, exist_ok=True)
    lines = [
        "package com.lockit.core.designsystem.theme",
        "",
        "import androidx.compose.ui.graphics.Color",
        "",
        "/**",
        " * Generated by tools/extract_assets.py from lock_it_material_you_design_system.md.",
        " * Seed color: #7C5DFA.",
        " */",
        "object LockItColorTokens {",
        '    val Seed = Color(0xFF7C5DFA)',
        "",
        "    object Light {",
    ]
    for k, v in light.items():
        name = to_camel(k)
        name = name[0].upper() + name[1:]
        lines.append(f"        val {name} = Color(0xFF{v.lstrip('#')})")
    lines.extend(["    }", "", "    object Dark {"])
    for k, v in dark.items():
        name = to_camel(k)
        name = name[0].upper() + name[1:]
        lines.append(f"        val {name} = Color(0xFF{v.lstrip('#')})")
    lines.extend(["    }", "", "    object Amoled {"])
    for k, v in amoled.items():
        name = to_camel(k)
        name = name[0].upper() + name[1:]
        lines.append(f"        val {name} = Color(0xFF{v.lstrip('#')})")
    lines.extend(["    }", "}", ""])
    TOKENS_OUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {TOKENS_OUT.relative_to(ROOT)} ({len(light)} light, {len(dark)} dark, {len(amoled)} amoled tokens)")


def build_mascot_verification_sheets() -> None:
    poses = ["happy", "sleepy", "waving", "celebrating", "stern", "peeking", "thinking"]
    cell = 280
    cols = 4
    rows = 2
    for bg_name, bg_col in [("white", (255, 255, 255, 255)), ("black", (0, 0, 0, 255))]:
        canvas = Image.new("RGBA", (cols * cell, rows * (cell + 26)), bg_col)
        draw = ImageDraw.Draw(canvas)
        txt_col = (0, 0, 0, 255) if bg_name == "white" else (255, 255, 255, 255)
        for idx, pose in enumerate(poses):
            p = DRAWABLES_DIR / f"mascot_{pose}.webp"
            im = Image.open(p).convert("RGBA")
            sz_orig = im.size
            kb = p.stat().st_size // 1024
            im.thumbnail((cell - 20, cell - 20), Image.Resampling.LANCZOS)
            r, c = divmod(idx, cols)
            x = c * cell + (cell - im.width) // 2
            y = r * (cell + 26) + 22 + (cell - im.height) // 2
            canvas.alpha_composite(im, (x, y))
            draw.text((c * cell + 8, r * (cell + 26) + 4), f"{pose} {sz_orig} {kb}KB", fill=txt_col)
        canvas.convert("RGB").save(f"/tmp/verify_webp_{bg_name}.png")
    print("Saved /tmp/verify_webp_white.png and /tmp/verify_webp_black.png")


def main() -> None:
    extract_mascot_poses()
    build_launcher_icon()
    light, dark, amoled = parse_color_tokens(DESIGN_SYSTEM_MD)
    write_color_tokens_kt(light, dark, amoled)
    build_mascot_verification_sheets()


if __name__ == "__main__":
    main()
