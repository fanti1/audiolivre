# Idiomas

Desde a versão 1.2, o Audiolivre lê um livro no idioma de quem ouve: traduzindo no próprio celular ou lendo no
original, com uma voz daquele idioma. Este documento registra como os idiomas foram escolhidos, com números que
qualquer pessoa pode refazer.

## Distribuição

Embutir uma voz e os tradutores de cada idioma deixaria o APK com uns 4,6 GB (tudo: 15 GB). Por isso só o
português (narrador Faber) vem no APK; cada outro idioma é baixado **uma vez**, quando a pessoa precisa dele
(cerca de 67 MB por voz e 36 MB por tradutor), e depois funciona sem internet.

## 1. Inventário (`qa/language_inventory.py`)

Cruza as vozes Piper publicadas pelo sherpa-onnx (só as de precisão total: nada de int8) com os modelos de
tradução do Firefox (mesmo filtro do app).

Pares de tradução utilizáveis: 114. Idiomas com voz Piper: 42. **Candidatos: 35.**

| idioma | vozes | regiões | voz de referência | voz MB | todas as vozes MB | tradução en↔L MB |
|---|---|---|---|---|---|---|
| ar | 5 | JO | vits-piper-ar_JO-SA_miro-high.tar.bz2 | 67 | 335 | 73 |
| ca | 3 | ES | vits-piper-ca_ES-upc_ona-medium.tar.bz2 | 67 | 120 | 73 |
| cs | 2 | CZ | vits-piper-cs_CZ-jirka-medium.tar.bz2 | 67 | 134 | 73 |
| da | 1 | DK | vits-piper-da_DK-talesyntese-medium.tar.bz2 | 67 | 67 | 44 |
| de | 17 | DE | vits-piper-de_DE-miro-high.tar.bz2 | 67 | 1259 | 74 |
| el | 1 | GR | vits-piper-el_GR-rapunzelina-low.tar.bz2 | 67 | 67 | 43 |
| en | 43 | GB,US | vits-piper-en_GB-miro-high.tar.bz2 | 67 | 3302 | 0 |
| es | 8 | AR,ES,MX | vits-piper-es_ES-miro-high.tar.bz2 | 67 | 558 | 74 |
| eu | 2 | ES | vits-piper-eu_ES-antton-medium.tar.bz2 | 67 | 134 | 72 |
| fa | 5 | IR | vits-piper-fa_IR-amir-medium.tar.bz2 | 67 | 336 | 43 |
| fi | 2 | FI | vits-piper-fi_FI-harri-medium.tar.bz2 | 67 | 134 | 73 |
| fr | 6 | FR | vits-piper-fr_FR-miro-high.tar.bz2 | 67 | 376 | 74 |
| hi | 3 | IN | vits-piper-hi_IN-rohan-medium.tar.bz2 | 67 | 202 | 44 |
| hu | 3 | HU | vits-piper-hu_HU-anna-medium.tar.bz2 | 67 | 202 | 73 |
| id | 1 | ID | vits-piper-id_ID-news_tts-medium.tar.bz2 | 67 | 67 | 43 |
| is | 4 | IS | vits-piper-is_IS-bui-medium.tar.bz2 | 67 | 269 | 73 |
| it | 4 | IT | vits-piper-it_IT-miro-high.tar.bz2 | 67 | 228 | 74 |
| lv | 1 | LV | vits-piper-lv_LV-aivars-medium.tar.bz2 | 67 | 67 | 58 |
| ml | 2 | IN | vits-piper-ml_IN-meera-medium.tar.bz2 | 67 | 134 | 44 |
| nl | 9 | BE,NL | vits-piper-nl_NL-miro-high.tar.bz2 | 67 | 523 | 74 |
| no | 1 | NO | vits-piper-no_NO-talesyntese-medium.tar.bz2 | 67 | 67 | 45 |
| pl | 8 | PL | vits-piper-pl_PL-bass-high.tar.bz2 | 116 | 586 | 73 |
| pt | 9 | BR,PT | vits-piper-pt_BR-miro-high.tar.bz2 | 67 | 605 | 73 |
| ro | 1 | RO | vits-piper-ro_RO-mihai-medium.tar.bz2 | 67 | 67 | 44 |
| ru | 4 | RU | vits-piper-ru_RU-irina-medium.tar.bz2 | 67 | 269 | 72 |
| sk | 1 | SK | vits-piper-sk_SK-lili-medium.tar.bz2 | 67 | 67 | 59 |
| sl | 1 | SI | vits-piper-sl_SI-artur-medium.tar.bz2 | 67 | 67 | 72 |
| sq | 1 | AL | vits-piper-sq_AL-edon-medium.tar.bz2 | 67 | 67 | 43 |
| sr | 1 | RS | vits-piper-sr_RS-serbski_institut-medium.tar.bz2 | 80 | 80 | 58 |
| sv | 3 | SE | vits-piper-sv_SE-nst-medium.tar.bz2 | 67 | 202 | 44 |
| tr | 3 | TR | vits-piper-tr_TR-fettah-medium.tar.bz2 | 67 | 202 | 44 |
| uk | 2 | UA | vits-piper-uk_UA-ukrainian_tts-medium.tar.bz2 | 80 | 107 | 57 |
| ur | 1 | PK | vits-piper-ur_PK-fasih-medium.tar.bz2 | 67 | 67 | 71 |
| vi | 3 | VN | vits-piper-vi_VN-vais1000-medium.tar.bz2 | 67 | 168 | 59 |
| zh | 3 | CN | vits-piper-zh_CN-chaowen-medium.tar.bz2 | 60 | 188 | 106 |

## Tamanho do APK por opção

- (c) atual, só Faber: **112 MB**
- (b) 1 voz por idioma + tradução en↔L de cada candidato: **4,585 MB**
- (a) todas as vozes + todos os modelos de tradução: **15,041 MB**
- Download sob demanda por idioma (1 voz + 2 modelos): mediana **139 MB**, máximo 189 MB

Limites: GitHub Releases aceita arquivo de até 2 GB; Google Play aceita APK/base de até 200 MB (asset packs à parte).

Sem voz Piper (só tradução): af, az, be, bg, bn, bs, et, gl, gu, he, hr, ja, kn, ko, lt, mr, ms, ta, te, th, tl, ug, zh-Hant

Com voz mas sem tradução nos dois sentidos: cy, ka, kk, ku, lb, ne, sw


## 2. Pronúncia (`qa/voice_bakeoff_multi.py`, `qa/whisper_baseline.py`, `qa/voice_catalog.py`)

Quem fez o app não consegue julgar de ouvido a pronúncia de 30 idiomas, então a medida é automática:

1. Cada voz candidata (até 4 por idioma, uma por locutor) lê as **mesmas 30 frases** do FLORES-200 (traduções
   humanas profissionais de um mesmo texto; frases com números ficam de fora), com as configurações do app.
2. O **Whisper large-v3** transcreve o áudio com o idioma fixado; a medida é a taxa de erro por caractere (CER).
3. Parte desse erro é do próprio Whisper, que entende pior alguns idiomas. Por isso o mesmo Whisper transcreve
   **gravações de pessoas nativas** lendo essas frases (FLEURS): esse é o "CER humano" de cada idioma.
4. Uma voz é aprovada quando: CER ≤ máx(3%, 2 × CER humano); sintetiza no máximo 3× mais devagar que o Faber
   (o que um celular aguenta); e no máximo 1 frase em 5 sai muito errada.
5. O ritmo (`pace`) de cada voz é a duração das mesmas frases comparada com a do Faber, para todas lerem na
   mesma velocidade; o gênero vem da altura média da voz.

Calibração: o Faber teve CER 1,1%, contra 1,2% de pessoas lendo português.

| idioma | CER humano | limite | voz | CER | ritmo | tom | resultado |
|---|---|---|---|---|---|---|---|
| ar | 0.028 | 0.056 | ar_JO-SA_miro-high | 0.114 | 1.14 | M 112 Hz | CER 0.114 > 0.056 |
| ar | 0.028 | 0.056 | ar_JO-kareem-medium | 0.126 | 1.45 | M 113 Hz | CER 0.126 > 0.056 |
| ar | 0.028 | 0.056 | ar_JO-SA_dii-high | 0.141 | 1.05 | F 189 Hz | CER 0.141 > 0.056; 7/30 frases ruins |
| ar | 0.028 | 0.056 | ar_JO-SA_miro_V2-high | 0.144 | 1.05 | M 103 Hz | CER 0.144 > 0.056 |
| ca | 0.016 | 0.033 | ca_ES-upc_ona-medium | 0.015 | 1.13 | F 183 Hz | **escolhida** |
| cs | 0.021 | 0.042 | cs_CZ-jirka-medium | 0.020 | 1.42 | M 158 Hz | **escolhida** |
| da | 0.047 | 0.095 | da_DK-talesyntese-medium | 0.026 | 0.92 | M 110 Hz | **escolhida** |
| de | 0.009 | 0.030 | de_DE-thorsten-high | 0.014 | 1.03 | M 127 Hz | 3.5x mais lenta que o Faber |
| de | 0.009 | 0.030 | de_DE-thorsten_emotional-medium | 0.017 | 1.18 | M 160 Hz | **escolhida** |
| de | 0.009 | 0.030 | de_DE-dii-high | 0.020 | 1.09 | F 179 Hz | **escolhida** |
| de | 0.009 | 0.030 | de_DE-miro-high | 0.023 | 1.08 | M 101 Hz | **escolhida** |
| el | 0.039 | 0.077 | el_GR-rapunzelina-low | 0.083 | 1.03 | F 195 Hz | CER 0.083 > 0.077 |
| en | 0.015 | 0.030 | en_US-lessac-high | 0.004 | 0.92 | F 185 Hz | 3.7x mais lenta que o Faber |
| en | 0.015 | 0.030 | en_GB-dii-high | 0.004 | 1.09 | F 200 Hz | **escolhida** |
| en | 0.015 | 0.030 | en_GB-miro-high | 0.004 | 1.05 | M 109 Hz | **escolhida** |
| en | 0.015 | 0.030 | en_GB-cori-high | 0.011 | 0.98 | F 208 Hz | 3.5x mais lenta que o Faber |
| es | 0.006 | 0.030 | es_ES-davefx-medium | 0.007 | 1.13 | M 126 Hz | **escolhida** |
| es | 0.006 | 0.030 | es_MX-claude-high | 0.007 | 1.26 | F 181 Hz | **escolhida** |
| es | 0.006 | 0.030 | es_ES-miro-high | 0.011 | 1.02 | M 111 Hz | **escolhida** |
| es | 0.006 | 0.030 | es_AR-daniela-high | 0.025 | 0.93 | F 179 Hz | 5.4x mais lenta que o Faber |
| eu | — | 0.030 | eu_ES-maider-medium | 0.064 | 1.21 | F 188 Hz | CER 0.064 > 0.030 |
| eu | — | 0.030 | eu_ES-antton-medium | 0.074 | 1.14 | M 130 Hz | CER 0.074 > 0.030 |
| fa | 0.053 | 0.106 | fa_IR-gyro-medium | 0.061 | 1.07 | M 101 Hz | **escolhida** |
| fa | 0.053 | 0.106 | fa_IR-ganji-medium | 0.064 | 1.38 | M 95 Hz | **escolhida** |
| fa | 0.053 | 0.106 | fa_IR-ganji_adabi-medium | 0.068 | 1.49 | M 99 Hz | **escolhida** |
| fa | 0.053 | 0.106 | fa_IR-amir-medium | 0.117 | 1.15 | M 138 Hz | CER 0.117 > 0.106 |
| fi | 0.012 | 0.030 | fi_FI-harri-medium | 0.014 | 1.22 | M 98 Hz | **escolhida** |
| fr | 0.025 | 0.049 | fr_FR-siwis-medium | 0.011 | 1.09 | F 199 Hz | **escolhida** |
| fr | 0.025 | 0.049 | fr_FR-miro-high | 0.017 | 1.26 | M 107 Hz | **escolhida** |
| fr | 0.025 | 0.049 | fr_FR-tom-medium | 0.017 | 1.14 | M 136 Hz | **escolhida** |
| fr | 0.025 | 0.049 | fr_FR-upmc-medium | 0.035 | 1.01 | F 225 Hz | aprovada |
| hi | 0.083 | 0.165 | hi_IN-rohan-medium | 0.058 | 1.31 | M 152 Hz | **escolhida** |
| hi | 0.083 | 0.165 | hi_IN-pratham-medium | 0.064 | 1.12 | M 106 Hz | **escolhida** |
| hi | 0.083 | 0.165 | hi_IN-priyamvada-medium | 0.068 | 1.38 | F 218 Hz | **escolhida** |
| hu | 0.045 | 0.091 | hu_HU-imre-medium | 0.025 | 1.19 | M 116 Hz | **escolhida** |
| hu | 0.045 | 0.091 | hu_HU-anna-medium | 0.029 | 1.15 | F 179 Hz | **escolhida** |
| hu | 0.045 | 0.091 | hu_HU-berta-medium | 0.039 | 1.15 | F 169 Hz | **escolhida** |
| id | 0.010 | 0.030 | id_ID-news_tts-medium | 0.008 | 1.24 | F 248 Hz | **escolhida** |
| is | 0.073 | 0.147 | is_IS-steinn-medium | 0.065 | 1.04 | M 134 Hz | **escolhida** |
| is | 0.073 | 0.147 | is_IS-salka-medium | 0.067 | 1.11 | F 227 Hz | **escolhida** |
| is | 0.073 | 0.147 | is_IS-ugla-medium | 0.075 | 0.96 | F 202 Hz | **escolhida** |
| is | 0.073 | 0.147 | is_IS-bui-medium | 0.092 | 1.05 | M 129 Hz | aprovada |
| it | 0.008 | 0.030 | it_IT-dii-high | 0.007 | 1.43 | F 205 Hz | **escolhida** |
| it | 0.008 | 0.030 | it_IT-miro-high | 0.010 | 1.46 | M 114 Hz | **escolhida** |
| it | 0.008 | 0.030 | it_IT-paola-medium | 0.013 | 1.00 | F 208 Hz | **escolhida** |
| lv | 0.036 | 0.073 | lv_LV-aivars-medium | 0.061 | 1.04 | M 111 Hz | **escolhida** |
| ml | — | 0.030 | ml_IN-meera-medium | 0.899 | 1.34 | F 240 Hz | CER 0.899 > 0.030; 30/30 frases ruins |
| ml | — | 0.030 | ml_IN-arjun-medium | 0.900 | 1.60 | M 137 Hz | CER 0.900 > 0.030; 30/30 frases ruins |
| nl | 0.013 | 0.030 | nl_BE-nathalie-medium | 0.015 | 0.93 | F 155 Hz | **escolhida** |
| nl | 0.013 | 0.030 | nl_BE-rdh-medium | 0.015 | 0.88 | M 106 Hz | **escolhida** |
| nl | 0.013 | 0.030 | nl_NL-dii-high | 0.036 | 0.86 | F 208 Hz | CER 0.036 > 0.030 |
| nl | 0.013 | 0.030 | nl_NL-miro-high | 0.049 | 0.89 | M 115 Hz | CER 0.049 > 0.030 |
| no | 0.026 | 0.051 | no_NO-talesyntese-medium | 0.027 | 0.80 | M 118 Hz | **escolhida** |
| pl | 0.021 | 0.041 | pl_PL-gosia-medium | 0.006 | 1.16 | F 204 Hz | **escolhida** |
| pl | 0.021 | 0.041 | pl_PL-jarvis_wg_glos-medium | 0.009 | 0.99 | M 110 Hz | **escolhida** |
| pl | 0.021 | 0.041 | pl_PL-darkman-medium | 0.013 | 1.13 | M 110 Hz | **escolhida** |
| pl | 0.021 | 0.041 | pl_PL-bass-high | 0.023 | 1.13 | M 77 Hz | 5.1x mais lenta que o Faber |
| ro | 0.027 | 0.054 | ro_RO-mihai-medium | 0.015 | 1.16 | M 125 Hz | **escolhida** |
| ru | 0.007 | 0.030 | ru_RU-irina-medium | 0.014 | 1.34 | F 179 Hz | **escolhida** |
| ru | 0.007 | 0.030 | ru_RU-ruslan-medium | 0.017 | 1.06 | M 114 Hz | **escolhida** |
| ru | 0.007 | 0.030 | ru_RU-dmitri-medium | 0.023 | 0.96 | M 179 Hz | **escolhida** |
| ru | 0.007 | 0.030 | ru_RU-denis-medium | 0.026 | 1.11 | M 140 Hz | aprovada |
| sk | 0.031 | 0.062 | sk_SK-lili-medium | 0.050 | 0.95 | F 192 Hz | **escolhida** |
| sl | 0.087 | 0.174 | sl_SI-artur-medium | 0.025 | 1.06 | M 93 Hz | **escolhida** |
| sq | — | 0.030 | sq_AL-edon-medium | 0.128 | 1.03 | M 106 Hz | CER 0.128 > 0.030 |
| sr | — | 0.030 | sr_RS-serbski_institut-medium | 0.811 | 1.60 | M 106 Hz | CER 0.811 > 0.030; 28/30 frases ruins |
| sv | 0.024 | 0.048 | sv_SE-nst-medium | 0.018 | 1.16 | M 80 Hz | **escolhida** |
| sv | 0.024 | 0.048 | sv_SE-alma-medium | 0.032 | 0.95 | F 185 Hz | **escolhida** |
| sv | 0.024 | 0.048 | sv_SE-lisa-medium | 0.036 | 0.88 | F 181 Hz | **escolhida** |
| tr | 0.018 | 0.037 | tr_TR-fahrettin-medium | 0.014 | 0.94 | M 110 Hz | **escolhida** |
| tr | 0.018 | 0.037 | tr_TR-dfki-medium | 0.019 | 1.09 | M 103 Hz | **escolhida** |
| tr | 0.018 | 0.037 | tr_TR-fettah-medium | 0.023 | 1.22 | F 185 Hz | **escolhida** |
| uk | 0.010 | 0.030 | uk_UA-ukrainian_tts-medium | 0.964 | 0.75 | F 341 Hz | CER 0.964 > 0.030; 30/30 frases ruins |
| ur | 0.068 | 0.136 | ur_PK-fasih-medium | 0.070 | 1.02 | M 104 Hz | **escolhida** |
| vi | 0.034 | 0.069 | vi_VN-vais1000-medium | 0.047 | 0.86 | F 233 Hz | **escolhida** |

Faber (referência, pt): CER 0.011, humano pt 0.012.
**Idiomas aprovados (26):** ca, cs, da, de, en, es, fa, fi, fr, hi, hu, id, is, it, lv, nl, no, pl, ro, ru, sk, sl, sv, tr, ur, vi.
**Fora por enquanto:** ar, el, eu, ml, sq, sr, uk.

### Por que alguns ficaram de fora

- **árabe, grego, basco, albanês**: o Whisper erra bem mais na voz do que na fala humana. A escrita árabe
  sem vogais marcadas é a causa provável no árabe.
- **ucraniano**: o único modelo usa um conjunto de fonemas que o espeak-ng não gera ("unknown phonemes"); a fala
  sai ininteligível.
- **sérvio e malaiala**: o Whisper escreve em outro alfabeto que o FLORES (latino × cirílico), e o mesmo
  acontece com a fala humana: a medida não vale. Ficam de fora até uma medida que compare alfabetos iguais.
- **chinês**: as vozes chinesas do Piper precisam de um léxico próprio, que o motor do app ainda não carrega.
