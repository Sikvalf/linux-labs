FROM jenkins/jenkins:lts-jdk17

USER root

ARG ALLURE_VERSION=2.29.0

RUN apt-get update \
    && apt-get install -y --no-install-recommends maven ansible sshpass curl unzip \
    && rm -rf /var/lib/apt/lists/* \
    && curl -fsSL "https://github.com/allure-framework/allure2/releases/download/${ALLURE_VERSION}/allure-${ALLURE_VERSION}.zip" -o /tmp/allure.zip \
    && unzip -q /tmp/allure.zip -d /opt \
    && mv "/opt/allure-${ALLURE_VERSION}" /opt/allure \
    && rm /tmp/allure.zip

COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt

ENV ALLURE_HOME=/opt/allure
ENV PATH=/opt/allure/bin:${PATH}

USER jenkins
