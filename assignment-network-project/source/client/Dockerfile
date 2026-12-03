# CHU Y: Dockerfile nay CHI DUOC SU DUNG CHO MOI TRUONG LOCAL DOCKER COMPOSE.
# Tren Render, Frontend duoc deploy duoi dang Static Site (Publish directory = .), khong dung Dockerfile nay.

FROM nginx:alpine
COPY ./nginx/default.conf /etc/nginx/conf.d/default.conf
COPY . /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
