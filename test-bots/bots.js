// Тестовые боты. Запуск: node bots.js [сколько] [арена]
const mineflayer = require('mineflayer')

const count = Number(process.argv[2] ?? 3)
const arena = process.argv[3] ?? 'test'

function createBot(name) {
  const bot = mineflayer.createBot({
    host: '127.0.0.1',
    port: 25565,
    username: name,
    version: '1.21.11',
    auth: 'offline',
  })
  let timer
  let joined = false

  const where = () => {
    const p = bot.entity.position
    return `${p.x.toFixed(1)} ${p.y.toFixed(1)} ${p.z.toFixed(1)}`
  }

  bot.once('spawn', () => {
    console.log(`${name}: зашёл на сервер`)
    // просится в игру, пока его не перенесут на платформу ожидания
    timer = setInterval(() => {
      if (!joined) bot.chat(`/bw join ${arena}`)
    }, 3000)
  })

  // даёт сдачи, если кто-то рядом
  bot.on('entityHurt', (entity) => {
    if (entity !== bot.entity) return
    const enemy = bot.nearestEntity((e) => e.type === 'player')
    if (enemy && enemy.position.distanceTo(bot.entity.position) < 4) bot.attack(enemy)
  })

  bot.on('forcedMove', () => {
    console.log(`${name}: перенесён на ${where()}`)
  })
  bot.on('death', () => console.log(`${name}: умер`))
  bot.on('messagestr', (message) => {
    if (message.includes('Ты в игре')) joined = true
    if (name === 'Bot1') console.log(`чат: ${message}`)
  })
  bot.on('kicked', (reason) => console.log(`${name}: кикнут ${JSON.stringify(reason)}`))
  bot.on('error', (error) => console.log(`${name}: ошибка ${error.message}`))
  bot.on('end', () => clearInterval(timer))
}

for (let i = 1; i <= count; i++) {
  setTimeout(() => createBot(`Bot${i}`), (i - 1) * 4500) // сервер не пускает слишком частые входы
}
