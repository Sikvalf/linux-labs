# Лабораторная работа 4 — Kubernetes

**Киселев Валерий Алексеевич, М13-601**

Проект из лабораторной работы №2 перенесён из Docker Compose в Kubernetes. Стек состоит из nginx, Spring Boot-приложения и PostgreSQL.

## Архитектура

```text
Пользователь → nginx:NodePort → app:8080 → PostgreSQL:5432
```

| Компонент | Реализация в Kubernetes |
|---|---|
| nginx | Deployment, ConfigMap и Service типа NodePort |
| Spring Boot | Deployment и Service типа ClusterIP |
| PostgreSQL | Deployment, Service типа ClusterIP и PersistentVolumeClaim |
| Настройки | ConfigMap `lab4-config` |
| Пароль PostgreSQL | Secret `db-secret`, создаётся локально и не коммитится |
| Данные PostgreSQL | PVC `db-pvc` объёмом 1 Gi |

Наружу доступен только nginx. Приложение и PostgreSQL доступны только внутри кластера.

## Содержимое каталога

- `app/` — исходники и Dockerfile приложения из Лабы №2;
- `k8s/00-config.yaml` — общие настройки;
- `k8s/01-postgres.yaml` — PostgreSQL, PVC и Service;
- `k8s/02-app.yaml` — приложение и Service;
- `k8s/03-nginx.yaml` — nginx, его конфигурация и NodePort;
- `docs/screenshots/` — подтверждения запуска и проверок.

## Требования

- Docker с поддержкой WSL2 или Docker Engine на Linux;
- kubectl;
- Minikube.

Все команды ниже выполняются из корня репозитория. Исходники приложения включены в каталог `lab4`, поэтому Docker Hub и дополнительные ветки для сборки не требуются.

## Запуск

### 1. Запустить Minikube

```bash
minikube start --driver=docker
kubectl config use-context minikube
```

### 2. Собрать и загрузить образ приложения

```bash
docker build -t lab2-app:1.0.0 ./lab4/app
minikube image load lab2-app:1.0.0
```

Образ собирается локально и загружается в Minikube.

### 3. Создать namespace и Secret

```bash
kubectl create namespace lab4 \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl -n lab4 create secret generic db-secret \
  --from-literal='POSTGRES_PASSWORD=123456' \
  --dry-run=client -o yaml | kubectl apply -f -
```

Пароль `123456` предназначен только для локального запуска лабораторной работы.

### 4. Развернуть приложение

```bash
kubectl apply -n lab4 -f lab4/k8s/
```

Дождаться готовности компонентов:

```bash
kubectl -n lab4 rollout status deployment/db --timeout=180s
kubectl -n lab4 rollout status deployment/app --timeout=180s
kubectl -n lab4 rollout status deployment/nginx --timeout=180s
```

Проверить поды, сервисы и постоянный том:

```bash
kubectl -n lab4 get pods,svc,pvc
```

Все поды должны быть в состоянии `1/1 Running`, а PVC — `Bound`.

## Проверка приложения

Получить URL nginx:

```bash
minikube service nginx -n lab4 --url
```

При использовании Docker-драйвера Minikube поддерживает туннель, поэтому терминал с этой командой нужно оставить открытым.

Во втором терминале подставить выданный URL:

```bash
BASE="http://127.0.0.1:<порт>"

curl -i "$BASE/health"
curl -i "$BASE/health/db"
curl -i "$BASE/"
```

Ожидаемые результаты:

- `GET /health` — HTTP 200 и `{"status":"UP"}`;
- `GET /health/db` — HTTP 200 и `{"db":"UP"}`;
- `GET /` — информация о приложении и список эндпоинтов.

Создать и получить заметку:

```bash
curl -i -X POST "$BASE/api/notes" \
  -H 'Content-Type: application/json' \
  -d '{"text":"hello from kubernetes"}'

curl -i "$BASE/api/notes"
```

POST должен вернуть HTTP 201, а GET — созданную заметку.

## Проверка сохранности данных

После создания заметки удалить под PostgreSQL:

```bash
kubectl -n lab4 delete pod -l app=db
```

Deployment создаст новый под автоматически. Дождаться его готовности и повторить запрос:

```bash
kubectl -n lab4 rollout status deployment/db --timeout=180s
sleep 10
curl -i "$BASE/api/notes"
```

Заметка сохраняется благодаря PersistentVolumeClaim.

## Скриншоты

### Поды, сервисы и PVC

![Поды, сервисы и PVC](docs/screenshots/Лаба4.1.png)

### Проверка health endpoints

![Проверка health endpoints](docs/screenshots/Лаба4.2.png)

### Создание и получение заметки

![Проверка API заметок](docs/screenshots/Лаба4.3.png)

### Сохранность данных после пересоздания PostgreSQL

![Сохранность данных](docs/screenshots/Лаба4.4.png)

## Остановка и удаление

Завершить туннель можно через Ctrl+C в терминале с командой `minikube service`.

Удалить все ресурсы приложения вместе с PVC и данными:

```bash
kubectl delete namespace lab4
```

Остановить Minikube:

```bash
minikube stop
```
