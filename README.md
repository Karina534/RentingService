Отчет: https://docs.google.com/document/d/1SC6faF4C03y6eFuRvkWMZ0H8RUjaqCMjabFXrbj_k28/edit?usp=sharing

## Документация проекта

- [Исходники портала MkDocs](docs/index.md)
- [Документация Postman](https://documenter.getpostman.com/view/41969215/2sBYPxzqag)

Чтобы открыть портал локально, выполните в PowerShell из корня проекта:

```powershell
python -m venv .venv-docs
.\.venv-docs\Scripts\python.exe -m pip install -r requirements-docs.txt
.\.venv-docs\Scripts\python.exe -m mkdocs serve
```

Откройте [localhost:8000](http://127.0.0.1:8000/). Для проверки перед публикацией выполните в отдельном терминале:

```powershell
.\.venv-docs\Scripts\python.exe -m mkdocs build --strict
```
