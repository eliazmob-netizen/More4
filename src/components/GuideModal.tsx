import { BookOpen, X } from 'lucide-react';

interface GuideModalProps {
  isOpen: boolean;
  onClose: () => void;
  onOpenPresets: () => void;
}

export function GuideModal({ isOpen, onClose, onOpenPresets }: GuideModalProps) {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-40 flex items-center justify-center bg-slate-950/70 p-3 backdrop-blur-sm sm:p-5">
      <section
        aria-label="Подробный гид по приложению"
        className="flex max-h-[92vh] w-full max-w-4xl flex-col overflow-hidden rounded-3xl border border-white/20 bg-[#081322]/96 shadow-[0_24px_80px_rgba(0,0,0,0.72)] backdrop-blur-xl"
      >
        <header className="flex items-center justify-between gap-3 border-b border-white/12 bg-[#0c1b30] px-5 py-4">
          <div className="flex items-center gap-2.5">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-emerald-400/35 bg-emerald-500/20 text-emerald-200">
              <BookOpen className="h-4 w-4" />
            </span>
            <div>
              <h2 className="text-base font-bold text-white sm:text-lg">
                Подробный гид · Море и небо
              </h2>
              <p className="text-xs text-slate-300">
                Как устроены предустановки, фиксация ключевого экрана, корабли и экономия заряда
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenPresets();
              }}
              className="rounded-xl border border-white/15 bg-white/8 px-3 py-2 text-xs font-semibold text-slate-100 transition hover:bg-white/15"
            >
              К пресетам
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="Закрыть гид"
              className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/15 bg-white/8 text-slate-200 transition hover:bg-white/15 hover:text-white"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </header>

        <div className="ocean-scroll flex-1 space-y-4 overflow-y-auto p-4 sm:p-5">
          {/* Блок 1: 50/50 горизонт и маяк */}
          <article className="grid grid-cols-1 gap-4 rounded-2xl border border-white/14 bg-[#0d1c31] p-4 md:grid-cols-[240px_1fr]">
            <svg viewBox="0 0 240 140" className="h-36 w-full rounded-xl border border-white/10 bg-[#07111e]">
              <defs>
                <linearGradient id="guideSky" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#1e3558" />
                  <stop offset="65%" stopColor="#6c4d66" />
                  <stop offset="100%" stopColor="#e88b55" />
                </linearGradient>
                <linearGradient id="guideSea" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#1d4968" />
                  <stop offset="100%" stopColor="#081a2c" />
                </linearGradient>
              </defs>
              <rect x="0" y="0" width="240" height="70" fill="url(#guideSky)" />
              <rect x="0" y="70" width="240" height="70" fill="url(#guideSea)" />
              <line x1="0" y1="70" x2="240" y2="70" stroke="#fbbf24" strokeDasharray="4 3" strokeWidth="1.4" />
              {/* Четверти экрана */}
              <line x1="60" y1="6" x2="60" y2="134" stroke="#94a3b8" strokeOpacity="0.28" strokeDasharray="2 3" />
              <line x1="120" y1="6" x2="120" y2="134" stroke="#94a3b8" strokeOpacity="0.28" strokeDasharray="2 3" />
              <line x1="180" y1="6" x2="180" y2="134" stroke="#38bdf8" strokeOpacity="0.55" strokeDasharray="3 3" />
              {/* Маяк в 4-й четверти */}
              <rect x="197" y="47" width="8" height="23" rx="1" fill="#f1f5f9" />
              <polygon points="195,47 207,47 201,40" fill="#ef4444" />
              <polygon points="201,44 125,24 125,58" fill="#fde68a" fillOpacity="0.22" />
              <circle cx="201" cy="44" r="3.5" fill="#fef08a" />
              <text x="10" y="20" fill="#f8fafc" fontSize="10" fontWeight="700">Небо 50%</text>
              <text x="10" y="128" fill="#cbd5e1" fontSize="10" fontWeight="700">Море 50%</text>
              <text x="184" y="20" fill="#7dd3fc" fontSize="9.5" fontWeight="700">4-я четв.</text>
            </svg>
            <div className="space-y-1.5">
              <h3 className="text-sm font-bold text-white">
                1. Классический кадр: горизонт 50/50 и маяк в 4-й четверти
              </h3>
              <p className="text-xs leading-relaxed text-slate-300">
                В пресетах «Авторежим», «Свежий бриз», «Ясный полдень» и «Симфония заката» (1–4) линия горизонта проходит ровно посередине экрана (наклон <span className="font-mono-tabular text-amber-200">+5°</span>), а маяк располагается в правой четвёртой четверти (<span className="font-mono-tabular text-amber-200">260.5°</span>).
              </p>
              <p className="text-xs leading-relaxed text-slate-400">
                Такая композиция оставляет центр и левую часть экрана спокойными — иконки рабочего стола хорошо читаются, а парусники проходят прямо по центру водной глади.
              </p>
            </div>
          </article>

          {/* Блок 2: Ключевой экран vs осмотр после крестика */}
          <article className="grid grid-cols-1 gap-4 rounded-2xl border border-white/14 bg-[#0d1c31] p-4 md:grid-cols-[240px_1fr]">
            <svg viewBox="0 0 240 140" className="h-36 w-full rounded-xl border border-white/10 bg-[#07111e]">
              <rect x="14" y="22" width="90" height="96" rx="12" fill="#0f2540" stroke="#fbbf24" strokeWidth="2" />
              <text x="59" y="43" textAnchor="middle" fill="#fde68a" fontSize="9.5" fontWeight="700">КЛЮЧЕВОЙ ЭКРАН</text>
              <text x="59" y="64" textAnchor="middle" fill="#cbd5e1" fontSize="9">Запоминается</text>
              <text x="59" y="77" textAnchor="middle" fill="#cbd5e1" fontSize="9">при выборе</text>
              <text x="59" y="102" textAnchor="middle" fill="#7dd3fc" fontSize="8.5">260.5° · +5°</text>

              <path d="M112 70 L132 70" stroke="#94a3b8" strokeWidth="1.6" strokeDasharray="3 2" />
              <polygon points="130,66 138,70 130,74" fill="#94a3b8" />

              <rect x="142" y="22" width="84" height="96" rx="12" fill="#0a192c" stroke="#38bdf8" strokeWidth="1.5" />
              <text x="184" y="43" textAnchor="middle" fill="#7dd3fc" fontSize="9.5" fontWeight="700">ПОСЛЕ «×»</text>
              <text x="184" y="63" textAnchor="middle" fill="#cbd5e1" fontSize="9">Крутите пальцем</text>
              <text x="184" y="76" textAnchor="middle" fill="#cbd5e1" fontSize="9">временно!</text>
              <text x="184" y="102" textAnchor="middle" fill="#34d399" fontSize="8.5">2× тап → возврат</text>
            </svg>
            <div className="space-y-1.5">
              <h3 className="text-sm font-bold text-white">
                2. Ключевой экран защищён от случайного сдвига после закрытия (×)
              </h3>
              <p className="text-xs leading-relaxed text-slate-300">
                После выбора пресета или кнопки <strong className="text-white">«Выставить ключевой кадр пальцем»</strong> позиция первого экрана надёжно сохраняется. Когда вы закрываете меню крестиком <strong className="text-white">(×)</strong>, вы можете свободно вращать камеру пальцем и любоваться морем со всех сторон — но сохранённый ключевой ракурс НЕ перезапишется.
              </p>
              <p className="text-xs leading-relaxed text-slate-400">
                Двойной тап по сцене мгновенно вернёт камеру в ваш сохранённый ключевой кадр, а на живых обоях и после перезапуска приложения всегда используется именно он.
              </p>
            </div>
          </article>

          {/* Блок 3: Экономия батареи на 1 экране */}
          <article className="grid grid-cols-1 gap-4 rounded-2xl border border-white/14 bg-[#0d1c31] p-4 md:grid-cols-[240px_1fr]">
            <svg viewBox="0 0 240 140" className="h-36 w-full rounded-xl border border-white/10 bg-[#07111e]">
              {/* Полный круг 360 */}
              <circle cx="62" cy="72" r="40" fill="none" stroke="#64748b" strokeWidth="2" strokeDasharray="4 3" />
              <path d="M62 72 L36 39 A40 40 0 0 1 88 39 Z" fill="#38bdf8" fillOpacity="0.22" stroke="#38bdf8" strokeWidth="1.5" />
              <text x="62" y="20" textAnchor="middle" fill="#94a3b8" fontSize="9" fontWeight="700">ПАНОРАМА 360°</text>
              <text x="62" y="96" textAnchor="middle" fill="#94a3b8" fontSize="8.5">вся сфера неба</text>

              {/* Сектор 1 экрана */}
              <path d="M178 92 L144 40 A54 54 0 0 1 212 40 Z" fill="#10b981" fillOpacity="0.28" stroke="#34d399" strokeWidth="2" />
              <rect x="163" y="54" width="30" height="44" rx="4" fill="none" stroke="#ecfdf5" strokeWidth="1.4" />
              <text x="178" y="20" textAnchor="middle" fill="#6ee7b7" fontSize="9" fontWeight="700">1 ЭКРАН (ЭКО)</text>
              <text x="178" y="114" textAnchor="middle" fill="#a7f3d0" fontSize="8.5">только видимый сектор</text>
            </svg>
            <div className="space-y-1.5">
              <h3 className="text-sm font-bold text-white">
                3. Один экран (экономия GPU и аккумулятора) vs Панорама
              </h3>
              <p className="text-xs leading-relaxed text-slate-300">
                Когда выбран режим <strong className="text-emerald-300">«1 экран»</strong> (именно он включён в пресетах 1–4), приложение вычисляет атмосферу неба только в видимом секторе экрана плюс запас на отражение волн, отключает расчёт невидимых объектов за спиной и сокращает лишние дальние шаги трассировки моря.
              </p>
              <p className="text-xs leading-relaxed text-slate-400">
                Если у вас несколько рабочих столов и вы хотите плавный поворот мира при свайпах — включите «Панорама» во вкладке «Сцена».
              </p>
            </div>
          </article>

          {/* Блок 4: Корабли и вёсла, оттенок ночи, планшеты */}
          <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
            <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-3.5">
              <h4 className="text-xs font-bold text-amber-300 uppercase">4. Вёсла Вингилота</h4>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-300">
                В штиль и при слабом ветре <strong className="text-white">ниже 18%</strong> вёсла выдвигаются в уключины и плавно гребут с брызгами на воде. Когда ветер усиливается, вёсла убираются внутрь корпуса, а паруса надуваются.
              </p>
            </article>

            <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-3.5">
              <h4 className="text-xs font-bold text-sky-300 uppercase">5. Оттенок ночи</h4>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-300">
                Во вкладке «Сцена» появился точный ползунок <strong className="text-white">«Оттенок ночи» (−60% … +80%)</strong> с кнопками ±. Он позволяет сделать ночь темнее и глубже для OLED-экрана или светлее для видимости волн и силуэта корабля.
              </p>
            </article>

            <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-3.5">
              <h4 className="text-xs font-bold text-emerald-300 uppercase">6. Планшеты и альбомы</h4>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-300">
                В альбомной ориентации и на широких планшетах проекция не обрезает небо и парусник, а плавно адаптирует угол обзора и масштаб элементов интерфейса.
              </p>
            </article>
          </div>

          {/* Блок 7: Траектория солнца и луны у маяка */}
          <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-4">
            <h3 className="text-sm font-bold text-white">
              7. Траектории солнца и луны у маяка (3-я четверть)
            </h3>
            <ul className="mt-1.5 list-disc space-y-1 pl-4 text-xs leading-relaxed text-slate-300">
              <li>
                Из-за смены сезонов и лунных фаз реальные солнце и луна уходят севернее или южнее. Чтобы закат и лунная дорожка оставались рядом с маяком в 3-й четверти, во вкладке <strong className="text-white">«Закаты»</strong> доступны переключатели <strong className="text-amber-300">«Траектория солнца»</strong> и <strong className="text-sky-300">«Траектория луны»</strong>.
              </li>
              <li>
                Режимы <strong className="text-white">«Точка заката на воде»</strong> и <strong className="text-white">«Точка луны на воде»</strong> (включены по умолчанию) фиксируют положение светил на <strong className="text-amber-200">66% ширины экрана</strong> — в 3-й четверти прямо рядом с маяком, в любое время года и на любом пресете.
              </li>
              <li>
                Ползунки <strong className="text-white">«Вход в воду»</strong> и <strong className="text-white">«Положение луны» (0–100%)</strong> на наглядных шкалах позволяют подвинуть солнце или луну в любую точку вдоль воды (<span className="font-mono-tabular text-slate-200">0%</span> — левый край, <span className="font-mono-tabular text-slate-200">50%</span> — центр, <span className="font-mono-tabular text-slate-200">66%</span> — у маяка, <span className="font-mono-tabular text-slate-200">83%</span> — прямо за башней).
              </li>
              <li>
                Режимы <strong className="text-white">«Естественная (по сезону / по фазе)»</strong> возвращают реальный астрономический азимут солнца и луны для вашей широты и даты.
              </li>
            </ul>
          </article>

          {/* Блок 8: Листание экранов (Панорама) и экран блокировки */}
          <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-4">
            <h3 className="text-sm font-bold text-white">
              8. Листание экранов (Панорама) и экран блокировки
            </h3>
            <p className="mt-1.5 text-xs leading-relaxed text-slate-300">
              Во вкладке <strong className="text-white">«Сцена»</strong> переключатель <strong className="text-emerald-300">«1 экран (Эконом) / Панорама 360°»</strong> выбирает между экономичным секторным рендером и плавным сдвигом горизонта при перелистывании рабочих столов. На Android-устройствах в Android-версии можно указать количество столов и центральный экран, а также применить сцену на рабочий стол и экран блокировки (на смартфонах с прошивкой Honor MagicOS, включая Honor 200 Pro, система разрешает сторонние живые обои только на рабочие столы, оставляя экран блокировки за встроенным «Журналом / Темами»; на Pixel, Xiaomi, Samsung, Motorola и Nothing блокировка поддерживается).
            </p>
          </article>

          {/* Блок 9: Полная 360° панорамная схема */}
          <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-4">
            <h3 className="text-sm font-bold text-white">
              9. Полная панорамная карта траекторий (центр — Маяк 268°)
            </h3>
            <p className="mt-1 text-xs leading-relaxed text-slate-300">
              Солнце восходит на Востоке (90°), поднимается над Югом (180°), садится рядом с Маяком (270°–295°) и уходит на Север (0°). «Луна в кадре» кружит справа от маяка (272°–275°), а Вингилот проходит по дуге слева направо перед маяком.
            </p>
            <img
              src="/panorama.jpg"
              alt="360° панорамная схема движения солнца, луны и кораблей относительно маяка"
              className="mt-3 w-full rounded-xl border border-white/15 object-cover"
            />
          </article>

          {/* Блок 10: Подробный справочник по каждому пункту настроек */}
          <article className="rounded-2xl border border-white/14 bg-[#0d1c31] p-4">
            <h3 className="text-sm font-bold text-white">
              10. Справочник по каждому пункту настроек
            </h3>
            <ul className="mt-2 space-y-1.5 text-xs leading-relaxed text-slate-300">
              <li>
                <strong className="text-white">Пресеты 1–4:</strong> «Авторежим» (живая погода по GPS + реальное время), «Свежий бриз» (живой ход суток с лёгкими облаками), «Ясный полдень» (вечный полдень 12:00 и лазурная вода), «Симфония заката» (непрерывный закат со сменой 5 палитр). Виджет погоды в готовых пресетах по умолчанию скрыт, его всегда можно включить во вкладке «Сцена».
              </li>
              <li>
                <strong className="text-white">Пресеты 5–8:</strong> «Ручная настройка» открывает панель вкладок; «Мои пресеты 6–8» сохраняют любую сцену кнопкой <strong className="text-sky-300">«Сохранить»</strong> и переименовываются через ✏️.
              </li>
              <li>
                <strong className="text-white">Вкладка «Закаты»:</strong> режим заката («По погоде» / «Случайный ↻»), 5 палитр неба/воды, быстрые сцены («Закат и маяк», «Закат + луна», «Август и маяк», «Облачная ночь»), время суток и ползунок «Час», чекбоксы «По часам» и «Сутки за минуту», а также <strong className="text-amber-300">«Траектория солнца»</strong> и <strong className="text-sky-300">«Траектория луны»</strong> («Луна в кадре», «Показать луну на небе») со шкалами вдоль воды.
              </li>
              <li>
                <strong className="text-white">Вкладка «Погода»:</strong> поиск города и реальная погода Open-Meteo, пресеты «Ясно / Бриз / Облачно / Пасмурно / Дождь / Шторм / Туман / Радуга» и ползунки «Облака», «Ветер», «Дождь», «Туман».
              </li>
              <li>
                <strong className="text-white">Вкладка «Корабли»:</strong> выбор модели (Большой трёхмачтовый Вингилот с 7 парами вёсел или Малый однопарусный), переключатель «Показывать корабли», мгновенный запуск «Вызвать сейчас», скорость «Быстрый», показ одного судна или чередование всех и качество 3D-детализации.
              </li>
              <li>
                <strong className="text-white">Вкладка «Маяки»:</strong> включение/выключение башни, выбор из 9 архитектур («Маяк с домиком», «Полосатый», «Каменный», «Портленд-Хед», «Эддистоун», «Пети-Мину», «Фанади-Хед», «Цитадель Драконьего Огня», «Часовня Святого Климента») и скорость луча прожектора («Фикс», «Медленно», «Быстро»).
              </li>
              <li>
                <strong className="text-white">Вкладка «Сцена»:</strong> режим «1 экран (Эконом) / Панорама 360°», фиксация ключевого кадра пальцем, режим гироскопа («Выкл / По горизонту / Полный 3D»), «Качка на волнах» (0–100%), ползунки «Горизонт» (0–360°), «Наклон» (−20°…+20°), «Оттенок ночи» (−60%…+80%), профиль «Красота / Реальные цвета», качество рендера и тумблеры объектов (Чайки, Капли, Плашка погоды).
              </li>
            </ul>
          </article>
        </div>
      </section>
    </div>
  );
}
