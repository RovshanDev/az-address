# az-address

[![CI](https://github.com/RovshanDev/az-address/actions/workflows/ci.yml/badge.svg)](https://github.com/RovshanDev/az-address/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Sərbəst formada yazılmış Azərbaycan ünvanlarını normallaşdıran və hissələrə ayıran Java kitabxanası.

*Java library that normalizes and parses free-form Azerbaijani addresses.*

> **Status:** v0.2.0 — Azərbaycan və ingilis yazılışlarını tanıyır. 68 test keçir; aşağıdakı məhdudiyyətlərə bax. Təkliflər və tanınmayan ünvan nümunələri üçün [issue açın](https://github.com/RovshanDev/az-address/issues).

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

## Quraşdırma

Kitabxana [JitPack](https://jitpack.io/#RovshanDev/az-address) ilə paylanır. Maven layihəsində `pom.xml`-ə əlavə edin:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.github.RovshanDev</groupId>
    <artifactId>az-address</artifactId>
    <version>v0.2.0</version>
</dependency>
```

Gradle:

```groovy
repositories { maven { url 'https://jitpack.io' } }
dependencies { implementation 'com.github.RovshanDev:az-address:v0.2.0' }
```

Java 21 və ya daha yeni versiya lazımdır.

## İstifadə

```java
AddressParser parser = new AddressParser();

parser.parse("Baki s., Nesimi r-nu, Nizami kuc. 96, m.12");
parser.parse("Nizami street 96, Nasimi district, Baku, apt 12");
// ikisi də: Address[city=Bakı, district=Nəsimi, street=Nizami, building=96, apartment=12]
```

Eyni ünvanın fərqli yazılışları bərabər `Address` obyektləri verir, ona görə `Set<Address>` dublikatları özü təmizləyir. Şəhər və ya küçə tapılmayanda nəticə `Optional.empty()` olur.

Tanınan işarə sözləri:

| Hissə | Nümunələr |
|---|---|
| Şəhər | `şəhəri`, `ş.`, `seheri`, `city` |
| Rayon | `rayonu`, `r-nu`, `r.`, `ray.`, `district` |
| Küçə / prospekt | `küçəsi`, `küç.`, `kuc`, `k.`, `prospekti`, `pr.`, `street`, `st.`, `avenue`, `ave` |
| Bina | `ev`, `bina`, `house` və ya küçədən sonrakı nömrə (`96`, `96A`, `12/4`) |
| Mənzil | `mənzil`, `m.`, `kv.`, `apt`, `flat` və ya bina nömrəsindən sonrakı ikinci nömrə |

Lüğətdə respublika tabeli 11 şəhər, Bakının 12 rayonu və ölkənin 67 rayonu var (60 + Naxçıvan MR-da 7). Şəhər və rayon adları ingilis yazılışı ilə də tanınır: `Baku`, `Ganja`, `Khatai`, `Nasimi`, `Gabala`, `Shamakhi`. Şəhər yazılmayıbsa: Bakının rayonu tanınanda şəhər `Bakı`, ölkə rayonu tanınanda isə rayonun adı götürülür (`Ağcabədi rayonu` → şəhər `Ağcabədi`).

Layihəni yığmaq üçün JDK 21 kifayətdir, Maven quraşdırmaq lazım deyil:

```bash
git clone https://github.com/RovshanDev/az-address.git
cd az-address
./mvnw verify
```

## Məhdudiyyətlər

- Kəndlər və qəsəbələr lüğətdə yoxdur; işarə sözü ilə (`şəhəri`) yazılanda yenə tanınır.
- Mərkəzi rayonla eyniadlı olmayan rayonlarda şəhər rayonun adı ilə götürülür (məs. `Abşeron rayonu` → şəhər `Abşeron`, əslində Xırdalan), əgər şəhər ayrıca yazılmayıbsa.
- Yazı səhvi yalnız şəhər və rayon adlarında, 5+ hərfli adlarda və bir hərflik səhvdə düzəldilir (Levenshtein məsafəsi 1): `agcebedi` → `Ağcabədi`, `Sumqayt` → `Sumqayıt`. İki ada eyni dərəcədə yaxındırsa, təxmin edilmir. Küçə adlarındakı səhvlər düzəldilmir.
- Vergülsüz və işarə sözsüz uzun yazılışlar səhv ayrıla bilər: `Bakı Xətai Babək pr 12` → küçə `Xətai Babək Pr`.
- Küçə adlarında `ə`, `ş`, `ç` hərfləri bərpa olunmur: `neftciler` → `Neftciler`.
- Ünvanın real mövcudluğu yoxlanmır: yalnız mətn emal olunur.
- Geokodlaşdırma üçün planlaşdırılan Nominatim (OpenStreetMap) saniyədə ən çoxu 1 sorğuya icazə verir.

## Roadmap

- [x] Layihə skeleti, CI
- [x] Ünvan modeli
- [x] Rayon və şəhər lüğəti
- [x] Normallaşdırma
- [x] Parser və real yazılış nümunələri ilə testlər
- [ ] Nominatim ilə geokodlaşdırma
- [x] v0.1.0 release (JitPack)
- [x] v0.2.0: ingilis yazılışı (`Baku`, `Khatai`, `street`, `apt`)
- [ ] v0.3: küçə adları lüğəti (OpenStreetMap, ODbL)
- [ ] Digər alətlərlə müqayisə (libpostal, Nominatim)

## Lisenziya

[MIT](LICENSE)
