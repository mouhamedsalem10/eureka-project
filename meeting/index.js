const express = require('express');
const { Eureka } = require('eureka-js-client');
const os = require('os');

const app = express();
const PORT = Number(process.env.PORT) || 8083;
const eurekaHost = process.env.EUREKA_HOST || 'localhost';
const instanceHost = process.env.INSTANCE_HOST || 'localhost';
const instanceIdHost = process.env.HOSTNAME || os.hostname();
const networkInterface = Object.values(os.networkInterfaces())
  .flat()
  .find((details) => details && details.family === 'IPv4' && !details.internal);
const instanceIp = process.env.INSTANCE_IP || (networkInterface && networkInterface.address) || '127.0.0.1';

app.get('/api/meetings/hello', (req, res) => {
  res.send(`Hello from Meeting on port ${PORT}`);
});

const client = new Eureka({
  instance: {
    app: 'MEETING',
    instanceId: `${instanceIdHost}:${PORT}`,
    hostName: instanceHost,
    ipAddr: instanceIp,
    port: { '$': PORT, '@enabled': true },
    vipAddress: 'meeting',
    statusPageUrl: `http://${instanceHost}:${PORT}/api/meetings/hello`,
    dataCenterInfo: {
      '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
      name: 'MyOwn',
    },
  },
  eureka: {
    host: eurekaHost,
    port: Number(process.env.EUREKA_PORT) || 8761,
    servicePath: '/eureka/apps/',
  },
});

app.listen(PORT, () => {
  console.log(`Meeting running on ${PORT}`);
  client.start((err) => console.log(err || 'Registered in Eureka'));
});

const stop = () => client.stop(() => process.exit(0));
process.on('SIGINT', stop);
process.on('SIGTERM', stop);