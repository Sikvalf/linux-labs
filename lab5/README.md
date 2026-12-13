# Лабораторная работа №5 — Jenkins, Allure, SonarQube, Nexus и Ansible

**Выполнил:** Киселев Валерий Алексеевич  
**Группа:** М13-601

## Что реализовано

В репозитории находятся исходный код Java-приложения, две Jenkins Pipeline jobs и код развёртывания Ansible.

Build job `lab5-build`:

1. Проверяет Java и Maven.
2. Получает исходный код из Git.
3. Запускает статический анализ SonarQube.
4. Запускает unit-тесты JUnit.
5. Формирует Allure-отчёт.
6. Собирает JAR и загружает его в raw-репозиторий Nexus.
7. Автоматически запускает `lab5-deploy`.

Deploy job `lab5-deploy`:

1. Получает код Ansible из Git.
2. Скачивает указанную версию JAR из Nexus.
3. Копирует приложение на отдельный хост через Ansible.
4. Запускает приложение и выводит его результат.

Каждая сборка сохраняется в Nexus под отдельной версией: `1.0.0-<BUILD_NUMBER>`.

## Структура

```text
lab5/
├── app/                         # Java 17, Maven, JUnit и Allure
├── jenkins/
│   ├── build.Jenkinsfile        # Сборка, анализ, тесты и Nexus
│   └── deploy.Jenkinsfile       # Загрузка из Nexus и Ansible
├── deploy/
│   ├── ansible/
│   │   ├── deploy.yml
│   │   └── inventory.ini
│   └── artifacts/               # Сюда deploy job скачивает JAR
├── infrastructure/
│   ├── docker-compose.yml       # Jenkins, SonarQube, Nexus и app-host
│   ├── jenkins/
│   └── app-host/
└── docs/screenshots/
```

## 1. Подготовка ветки

Каталог `lab5` должен находиться в корне локального репозитория `linux-labs`.

```bash
cd ~/linux-labs
git switch master
git pull origin master
git switch -c lab5-jenkins-ansible
git add lab5
git diff --cached --check
git status
```

Коммит и push:

```bash
git commit -m "Киселев Валерий Алексеевич — Лабораторная работа 5: Jenkins и Ansible"
git push -u origin lab5-jenkins-ansible
```

## 2. Запуск инфраструктуры

Требуются Docker Desktop с WSL Integration и свободные порты `8080`, `8081`, `9000` и `2222`.

```bash
cd ~/linux-labs
docker compose -f lab5/infrastructure/docker-compose.yml up -d --build
docker compose -f lab5/infrastructure/docker-compose.yml ps
```

Первый запуск может занять несколько минут: Docker скачивает образы, Jenkins устанавливает плагины, SonarQube и Nexus инициализируют хранилища.

Адреса:

- Jenkins: http://localhost:18080
- SonarQube: http://localhost:9000
- Nexus: http://localhost:8081

Проверка контейнеров:

```bash
docker ps --filter name=lab5-
```

## 3. Настройка Jenkins

Получить начальный пароль администратора:

```bash
docker exec lab5-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

Открыть http://localhost:18080, ввести пароль и создать администратора. Необходимые плагины уже перечислены в `infrastructure/jenkins/plugins.txt` и устанавливаются при сборке образа.

### Global Tool Configuration

Открыть **Manage Jenkins → Tools** и добавить:

| Инструмент | Name | Каталог |
|---|---|---|
| JDK | `jdk17` | `/opt/java/openjdk` |
| Maven | `maven3` | `/usr/share/maven` |
| Allure Commandline | `allure` | `/opt/allure` |

Для JDK и Maven снять **Install automatically** и указать **JAVA_HOME** / **MAVEN_HOME**. Для Allure указать **ALLURE_HOME**.

### SonarQube server

Сначала создать токен в SonarQube по разделу ниже. Затем открыть **Manage Jenkins → System → SonarQube servers**:

- **Name:** `sonarqube`
- **Server URL:** `http://sonarqube:9000`
- **Server authentication token:** credential `sonar_token`

Сохранить настройки.

### Credentials

Открыть **Manage Jenkins → Credentials → System → Global credentials** и создать:

| ID | Тип | Значение |
|---|---|---|
| `nexus_cred` | Username with password | Логин и новый пароль администратора Nexus |
| `app_host_ssh` | Username with password | Логин `ansible`, пароль `123456` |
| `sonar_token` | Secret text | Токен SonarQube |

Пароль `123456` используется только для локального контейнера-хоста. Токены и пароли реальных систем в репозиторий не добавляются.

## 4. Настройка SonarQube

1. Открыть http://localhost:9000.
2. Войти с начальными данными `admin` / `admin` и сменить пароль.
3. Открыть **User → My Account → Security**.
4. Создать токен типа **User Token**.
5. Сохранить его в Jenkins credential `sonar_token`.

Отдельный проект вручную создавать не нужно: Maven SonarQube Scanner создаст его при первом анализе.

## 5. Настройка Nexus

Получить начальный пароль:

```bash
docker exec lab5-nexus cat /nexus-data/admin.password
```

1. Открыть http://localhost:8081 и войти как `admin`.
2. Завершить мастер первоначальной настройки и задать новый пароль.
3. Открыть **Settings → Repositories → Create repository**.
4. Выбрать **raw (hosted)**.
5. Указать имя `lab5-artifacts` и сохранить репозиторий.
6. Сохранить логин и новый пароль администратора в Jenkins credential `nexus_cred`.

## 6. Создание Pipeline jobs

Перед этим шагом ветка `lab5-jenkins-ansible` уже должна быть отправлена на GitHub.

### Build job

1. **Jenkins → New Item**.
2. Имя: `lab5-build`, тип: **Pipeline**.
3. В разделе **Pipeline** выбрать **Pipeline script from SCM**.
4. **SCM:** Git.
5. **Repository URL:** `https://github.com/Sikvalf/linux-labs.git`.
6. **Branch Specifier:** `*/lab5-jenkins-ansible`.
7. **Script Path:** `lab5/jenkins/build.Jenkinsfile`.
8. Сохранить.

### Deploy job

Создать вторую Pipeline job с именем `lab5-deploy` и теми же настройками Git, но указать:

```text
Script Path: lab5/jenkins/deploy.Jenkinsfile
```

Имена jobs должны совпадать с указанными: build job автоматически вызывает именно `lab5-deploy`.

## 7. Запуск и проверка

В Jenkins открыть `lab5-build` и нажать **Build Now**.

После успешной сборки должны появиться:

- зелёные стадии Environment Check, Git clone, SonarQube Analysis, Run test, Generate Allure report, Deploy to Nexus и Run Job;
- JUnit-отчёт с двумя успешными тестами;
- Allure-отчёт на странице сборки;
- артефакт `allure-1.0.0.jar` на странице Jenkins build;
- объект `allure/1.0.0-<BUILD_NUMBER>/allure.jar` в Nexus;
- автоматически запущенная job `lab5-deploy`.

В консоли `lab5-deploy` Ansible должен вывести:

```text
5 + 10 = 15
5 - 10 = -5
```

Для отдельного ручного запуска deploy job нужно выбрать **Build with Parameters** и указать версию существующего артефакта, например `1.0.0-1`.

Проверить содержимое Nexus можно через **Browse → lab5-artifacts → allure**.

## 8. Скриншоты для отчёта

Сохранить изображения в `lab5/docs/screenshots/`:

| Файл | Что показать |
|---|---|
| `Лаба5.1.png` | Успешные стадии `lab5-build` |
| `Лаба5.2.png` | Allure-отчёт с двумя тестами |
| `Лаба5.3.png` | Проект и результат анализа в SonarQube |
| `Лаба5.4.png` | Загруженный JAR в Nexus |
| `Лаба5.5.png` | Успешный Ansible deploy и вывод приложения |

После добавления скриншотов обновить ссылки при необходимости, затем самостоятельно создать коммит и push:

```bash
git add lab5
git commit -m "Добавлены результаты запуска лабораторной работы 5"
git push
```

## 9. Полезные команды

Локальная проверка приложения без Jenkins:

```bash
cd ~/linux-labs
mvn -f lab5/app/pom.xml clean package
java -jar lab5/app/target/allure-1.0.0.jar
```

Просмотр логов:

```bash
docker logs lab5-jenkins
docker logs lab5-sonarqube
docker logs lab5-nexus
```

Остановка инфраструктуры с сохранением данных:

```bash
docker compose -f lab5/infrastructure/docker-compose.yml down
```

Полное удаление контейнеров и локальных данных лабораторной:

```bash
docker compose -f lab5/infrastructure/docker-compose.yml down -v
```
