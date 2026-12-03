FROM node:22-alpine AS assets
WORKDIR /assets
COPY package.json ./
RUN npm install --omit=dev --no-audit --no-fund

FROM nginx:stable-alpine
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY index.html /usr/share/nginx/html/
COPY style.css /usr/share/nginx/html/style.css
COPY js/ /usr/share/nginx/html/js/
COPY --from=assets /assets/node_modules/@stomp/stompjs/bundles/stomp.umd.min.js /usr/share/nginx/html/vendor/stomp.umd.min.js
COPY --from=assets /assets/node_modules/chart.js/dist/chart.umd.js /usr/share/nginx/html/vendor/chart.umd.js
COPY --from=assets /assets/node_modules/bootstrap-icons/font/bootstrap-icons.min.css /usr/share/nginx/html/vendor/bootstrap-icons.css
COPY --from=assets /assets/node_modules/bootstrap-icons/font/fonts/ /usr/share/nginx/html/vendor/fonts/
EXPOSE 80
