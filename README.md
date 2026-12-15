# az-address

[![CI](https://github.com/RovshanDev/az-address/actions/workflows/ci.yml/badge.svg)](https://github.com/RovshanDev/az-address/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Sərbəst formada yazılmış Azərbaycan ünvanlarını normallaşdıran və hissələrə ayıran Java kitabxanası.

*Java library that normalizes and parses free-form Azerbaijani addresses.*

> **Status:** ilkin mərhələ. Hazırda yalnız layihə skeleti var, parser hələ yazılmayıb.

## Problem

Eyni ünvan onlayn mağaza, kuryer və bank bazalarında fərqli formalarda yazılır. Məsələn:

```text
Bakı şəhəri, Nəsimi rayonu, Nizami küçəsi 96, mənzil 12
Baki s., Nesimi r-nu, Nizami kuc. 96, m.12
nizami kuc 96 menzil 12 nesimi baki
```

İnsan üçün bunlar eyni yerdir, sadə mətn müqayisəsi üçün isə üç fərqli ünvan. Nəticədə axtarış işləmir və müştəri qeydləri dublikat olur.

## Həll

Planlaşdırılan axın:

```mermaid
flowchart LR
    A[Sərbəst mətn] --> B[normalize]
    B --> C[parser]
    C --> D[model]
    D -.-> E[geocode]
```

| Paket | Məqsəd |
|---|---|
| `normalize` | Qısaltmaları və latın hərfli variantları (ə→e, ş→sh/s, ç→ch/c) vahid formaya gətirmək |
| `parser` | Mətni şəhər, rayon, küçə, bina və mənzilə ayırmaq |
| `model` | Nəticəni saxlayan tiplər |
| `geocode` | Ünvanı koordinata çevirmək (istəyə bağlı) |

## İstifadə

İctimai API hələ yoxdur, nümunə v0.1 ilə əlavə olunacaq. Layihəni yığmaq üçün JDK 21 kifayətdir, Maven quraşdırmaq lazım deyil:

```bash
git clone https://github.com/RovshanDev/az-address.git
cd az-address
./mvnw verify
```

## Məhdudiyyətlər

- Parser hələ yazılmayıb, kitabxana istifadəyə hazır deyil.
- Ünvanın real mövcudluğunu yoxlamaq məqsəd deyil: yalnız mətn emal olunur.
- Geokodlaşdırma üçün planlaşdırılan Nominatim (OpenStreetMap) saniyədə ən çoxu 1 sorğuya icazə verir.

## Roadmap

- [x] Layihə skeleti, CI
- [ ] Ünvan modeli
- [ ] Rayon və şəhər lüğəti
- [ ] Normallaşdırma
- [ ] Parser və real yazılış nümunələri ilə testlər
- [ ] Nominatim ilə geokodlaşdırma
- [ ] v0.1.0 release (JitPack)

## Lisenziya

[MIT](LICENSE)
