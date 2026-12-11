const http = require('node:http');
const amqp = require('amqplib');

const queue = process.env.BOOKING_QUEUE || 'cinebook.booking.created';
const amqpConfig = {
  protocol: 'amqp',
  hostname: process.env.RABBITMQ_HOST || 'localhost',
  port: Number(process.env.RABBITMQ_PORT || 5672),
  username: process.env.RABBITMQ_USER || 'cinebook',
  password: process.env.RABBITMQ_PASSWORD || 'cinebook_dev_password',
  vhost: process.env.RABBITMQ_VHOST || '/',
};
const healthPort = Number(process.env.HEALTH_PORT || 3001);
let ready = false;
let stopping = false;
let connection;
let channel;

const health = http.createServer((request, response) => {
  if (request.url !== '/health') {
    response.writeHead(404).end('Not found');
    return;
  }
  response.writeHead(ready ? 200 : 503, { 'content-type': 'application/json' });
  response.end(JSON.stringify({ service: 'cinebook-booking-worker', ready }));
});

const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function consume() {
  let retryMs = 1000;
  while (!stopping) {
    try {
      connection = await amqp.connect(amqpConfig);
      connection.on('error', (error) => console.error('RabbitMQ connection error:', error.message));
      const closed = new Promise((resolve) => connection.once('close', resolve));
      channel = await connection.createChannel();
      channel.on('error', (error) => console.error('RabbitMQ channel error:', error.message));
      await channel.assertQueue(queue, { durable: true });
      await channel.prefetch(10);
      await channel.consume(queue, (message) => {
        if (!message) return;
        try {
          const event = JSON.parse(message.content.toString('utf8'));
          if (event.eventType !== 'booking.created' || !event.confirmationCode) {
            throw new Error('Unexpected booking event payload');
          }
          console.log(JSON.stringify({
            received: event.eventType,
            movieTitle: event.movieTitle,
            city: event.city,
            showDate: event.showDate,
            showTime: event.showTime,
            seats: event.seats,
            total: event.total,
          }));
          channel.ack(message);
        } catch (error) {
          console.error('Discarding invalid booking event:', error.message);
          channel.nack(message, false, false);
        }
      }, { noAck: false });
      ready = true;
      retryMs = 1000;
      console.log(`Listening for booking events on ${queue}`);
      await closed;
    } catch (error) {
      console.error('RabbitMQ unavailable:', error.message);
    } finally {
      ready = false;
      channel = undefined;
      connection = undefined;
    }
    if (!stopping) {
      await pause(retryMs);
      retryMs = Math.min(retryMs * 2, 30000);
    }
  }
}

health.listen(healthPort, '0.0.0.0', () => console.log(`Health endpoint on :${healthPort}/health`));
consume().catch((error) => {
  console.error('Booking worker stopped unexpectedly:', error);
  process.exitCode = 1;
});

async function shutdown() {
  stopping = true;
  ready = false;
  health.close();
  try { await channel?.close(); } catch {}
  try { await connection?.close(); } catch {}
}

process.once('SIGTERM', shutdown);
process.once('SIGINT', shutdown);
