# Okyaa

Client Android pour parcourir des créations partagées en torrent : recherche, fiches détaillées, liste des fichiers, liens magnet et créateurs suivis. L'interface est pensée comme une console : police monospace, colonnes alignées, actions au clavier.

```
okyaa:~$ search "aquarelle" --sort seeders        [@] [tri]
> aquarelle
──────────────────────────────────────────────────────────
TITRE                                    TAILLE      S/L
Pack de brushes aquarelle v3                88M     42/9
Études aquarelle, carnet 4                 310M     19/3
```

## Fonctionnalités

- **Recherche** par titre, ou par créateur avec `@nom`. Une suggestion « voir @nom » apparaît quand la recherche peut désigner un créateur.
- **Filtres** par sous-catégorie, et **tri** par date, seeders, téléchargements ou taille.
- **Défilement infini**, et tirer vers le bas pour rafraîchir.
- **Santé du swarm** en un coup d'œil : seeders en vert (sain), orange (fragile) ou rouge (aucun seeder).
- **Fiche détaillée** :
  - statistiques (taille, seeders, leechers, téléchargements) ;
  - description en markdown, avec images, liens, code et tableaux ;
  - infohash et informations du créateur.
- **Liste des fichiers** lue directement dans le `.torrent`, affichée en arbre avec la taille de chaque fichier, le nombre de pièces et les trackers.
- **Actions** :
  - `[m]` ouvre le magnet dans ton client torrent, ou le copie si aucun n'est installé ;
  - `[t]` télécharge le `.torrent` ;
  - `[c]` copie le lien ;
  - `[s]` partage ;
  - `[*]` ajoute la création aux favoris.
- **Créateurs suivis** : `[☆ suivre]` sur une fiche, et la liste complète via `[@]`.

## Installation

Télécharge `okyaa-<version>.apk` depuis la page [Releases](../../releases), puis ouvre-le sur ton téléphone. Android 8.0 (API 26) minimum.

Les APK publiés ici sont signés avec une clé de debug : ils s'installent sans souci sur ton appareil, mais ne sont pas destinés à un store.

## Configuration du serveur

L'adresse du serveur est figée au moment du build. Elle se règle dans [`gradle.properties`](gradle.properties) :

```properties
serverUrl=http://192.168.1.20:8000
```

Tu peux aussi la passer en ligne de commande :

```powershell
.\gradlew assembleRelease -PserverUrl=https://mon-serveur.example
```

| Cas | Adresse |
|---|---|
| Développement, téléphone relié en adb | `http://localhost:8000`, avec `adb reverse tcp:8000 tcp:8000` |
| Téléphone sur le même Wi-Fi que le serveur | `http://<IP locale du PC>:8000`, serveur lancé sur `0.0.0.0` |
| Serveur en ligne | `https://ton-domaine` |

## API attendue

L'app parle à une API JSON qui suit le format de [Nyaa-API](https://nyaaapi.onrender.com/docs).

| Route | Rôle |
|---|---|
| `GET /nyaa?q&category&sub_category&sort&order&page` | Recherche paginée |
| `GET /nyaa/user/{nom}?q&category&sub_category&sort&order&page` | Créations d'un créateur |
| `GET /nyaa/id/{id}` | Détail d'une création |

- `sort` vaut `id`, `seeders`, `leechers`, `downloads` ou `size`, et `order` vaut `asc` ou `desc`.
- `category` et `sub_category` vont toujours ensemble.
- Une page vide (`"data": []`) marque la fin de la liste.

Une recherche renvoie `{"count": n, "data": [ … ]}`. Le détail renvoie `{"data": { … }}`. Exemple d'objet :

```json
{
  "title": "Pack de brushes aquarelle v3",
  "link": "https://mon-serveur.example/view/42",
  "category": "Pictures - Graphics",
  "size": "88.0 MiB",
  "time": "2026-12-14 21:40",
  "seeders": 42,
  "leechers": 9,
  "downloads": 608,
  "magnet": "magnet:?xt=urn:btih:…",
  "torrent": "https://mon-serveur.example/download/42.torrent",
  "uploader": "kaito",
  "information": "…",
  "infohash": "…",
  "description": "#### Contenu\n![](https://…/apercu.webp)\n- 24 brushes…"
}
```

L'identifiant d'une création est le dernier segment de `link`. Les champs `uploader`, `information`, `infohash` et `description` ne sont lus que sur la route détail. `description` est en markdown et peut contenir des images et du HTML. Seul `title` est obligatoire : les autres champs peuvent manquer.

## Compiler

Prérequis : JDK 17 ou plus récent, et le SDK Android (API 35).

```powershell
.\gradlew installDebug      # compile et installe la version debug sur le téléphone branché
.\gradlew assembleRelease   # app\build\outputs\apk\release\app-release.apk
```

### Signer avec ta propre clé

1. Crée une clé une seule fois, et garde-la précieusement avec son mot de passe :

   ```powershell
   keytool -genkeypair -v -keystore okyaa-release.jks -alias okyaa -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Crée `keystore.properties` à la racine du projet. Ce fichier est ignoré par git, ne le partage jamais :

   ```properties
   storeFile=okyaa-release.jks
   storePassword=…
   keyAlias=okyaa
   keyPassword=…
   ```

3. Lance `.\gradlew assembleRelease`. Sans ce fichier, la release est signée avec la clé de debug.

## Stack technique

- Kotlin, Jetpack Compose, Material 3
- OkHttp et kotlinx.serialization pour l'API
- Markwon pour le rendu markdown et les images de description
- Un décodeur bencode maison pour lire les `.torrent`

```
app/src/main/java/…/
├─ data/
│  ├─ Api.kt          routes, erreurs, téléchargement du .torrent
│  ├─ Prefs.kt        favoris et créateurs suivis
│  └─ Torrent.kt      décodeur bencode, liste des fichiers
├─ ui/
│  ├─ ListScreen.kt   recherche, filtres, liste
│  ├─ DetailScreen.kt fiche d'une création
│  ├─ FilesSection.kt arbre des fichiers
│  ├─ CreatorsScreen.kt
│  ├─ Markdown.kt     description markdown
│  ├─ Console.kt      composants du style console
│  └─ Theme.kt        couleurs, typo, sous-catégories
└─ MainActivity.kt    navigation
```
