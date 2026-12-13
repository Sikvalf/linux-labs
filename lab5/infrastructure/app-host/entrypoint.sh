#!/bin/sh
set -eu

echo "ansible:${APP_PASSWORD:-123456}" | chpasswd
ssh-keygen -A
printf '\nPasswordAuthentication yes\n' >> /etc/ssh/sshd_config
exec /usr/sbin/sshd -D
