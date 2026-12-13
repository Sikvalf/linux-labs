# Лабораторная работа №5 — Jenkins, Allure, SonarQube, Nexus и Ansible

**Выполнил:** Киселев Валерий Алексеевич  
**Группа:** М13-601

## Реализация

Подготовлены две Jenkins Pipeline jobs.

`lab5-build`:

1. Проверяет Java и Maven.
2. Запускает статический анализ SonarQube.
3. Запускает unit-тесты JUnit.
4. Формирует Allure-отчёт.
5. Собирает JAR и загружает его в Nexus.
6. Запускает `lab5-deploy`.

`lab5-deploy`:

1. Скачивает JAR из Nexus.
2. Копирует его на отдельный хост через Ansible.
3. Запускает приложение и выводит результат.

Артефакты сохраняются в Nexus как `allure/1.0.0-<BUILD_NUMBER>/allure.jar`.

## Текущее состояние

- Контейнеры Jenkins, SonarQube, Nexus и `app-host` запущены.
- В Jenkins настроены JDK 17, Maven, Allure и необходимые credentials.
- Настроены подключение к SonarQube и raw-репозиторий Nexus `lab5-artifacts`.
- Java-приложение проверено отдельно: unit-тесты проходят, JAR собирается и запускается.
- Полный pipeline в Jenkins не запускался.

## Запуск инфраструктуры

Требуются Docker Desktop с WSL Integration и свободные порты `8081`, `9000` и `2222`. Для Jenkins Docker автоматически выбирает свободный порт.

```bash
cd ~/linux-labs
docker compose -f lab5/infrastructure/docker-compose.yml up -d --build
docker compose -f lab5/infrastructure/docker-compose.yml ps
```

Адреса сервисов:

- SonarQube: http://localhost:9000;
- Nexus: http://localhost:8081;
- порт Jenkins покажет команда:

```bash
docker compose -f lab5/infrastructure/docker-compose.yml port jenkins 8080
```

Начальный пароль Jenkins:

```bash
docker exec lab5-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

## Настройка Jenkins

В **Manage Jenkins → Tools** необходимо указать:

| Инструмент | Name | Каталог |
|---|---|---|
| JDK | `jdk17` | `/opt/java/openjdk` |
| Maven | `maven3` | `/usr/share/maven` |
| Allure Commandline | `allure` | `/opt/allure` |

Для всех инструментов отключается **Install automatically**.

В **Manage Jenkins → Credentials → System → Global credentials** создаются:

| ID | Тип | Значение |
|---|---|---|
| `nexus_cred` | Username with password | Данные администратора Nexus |
| `app_host_ssh` | Username with password | `ansible` / `123456` |
| `sonar_token` | Secret text | Токен SonarQube |

Пароль `123456` используется только локальным контейнером `app-host`.

## Настройка SonarQube и Nexus

В SonarQube необходимо войти с начальными данными `admin` / `admin`, сменить пароль и создать **User Token** в **My Account → Security**.

В **Manage Jenkins → System → SonarQube servers** указывается:

```text
Name: sonarqube
Server URL: http://sonarqube:9000
Server authentication token: sonar_token
```

Начальный пароль Nexus:

```bash
docker exec lab5-nexus cat /nexus-data/admin.password
```

В Nexus создаётся репозиторий **raw (hosted)** с именем `lab5-artifacts`. Данные администратора сохраняются в Jenkins credential `nexus_cred`.

## Создание jobs

Для `lab5-build` создаётся **Pipeline** со следующими параметрами:

```text
Definition: Pipeline script from SCM
SCM: Git
Repository URL: file:///repo
Branch Specifier: */lab5-jenkins-ansible
Script Path: lab5/jenkins/build.Jenkinsfile
```

Для `lab5-deploy` параметры те же, кроме:

```text
Script Path: lab5/jenkins/deploy.Jenkinsfile
```

Имя deploy job должно быть именно `lab5-deploy`, поскольку оно указано в build pipeline.

## Запуск

Для запуска всей цепочки необходимо открыть `lab5-build` и нажать **Build Now**. После загрузки артефакта build job автоматически запустит `lab5-deploy`.

Deploy job также поддерживает ручной запуск через **Build with Parameters**. Параметр `ARTIFACT_VERSION` должен соответствовать существующей версии в Nexus, например `1.0.0-1`.

## Остановка

Остановка с сохранением данных:

```bash
docker compose -f lab5/infrastructure/docker-compose.yml down
```

Удаление контейнеров и локальных данных:

```bash
docker compose -f lab5/infrastructure/docker-compose.yml down -v
```
