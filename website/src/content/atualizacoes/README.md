# Updates (/atualizacoes/)

One folder per update, named by its version, exactly as the update editor exports it in its zip:

```
0.5.3/
  index.md        versao, nome (optional) and data between --- lines, then the text
  barco.webp      its pictures, beside it
```

The owner writes updates in the editor (`npm run editor` builds it, see the website README); the lead unzips the
editor's `atualizacao-<versao>.zip` here, then runs `npm run build` (its tests check every folder). The text's
format is described at the top of `src/scripts/atualizacoes.ts`.
