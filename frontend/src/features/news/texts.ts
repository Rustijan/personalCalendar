import { signed } from '../personalization/texts';

/** All visible texts of the news tile. */
export const newsTexts = {
  title: 'Новости',
  loading: 'Загружаем новости…',
  alwaysCurrent: 'Новости не зависят от дня, выбранного в календаре. Источники опрашиваются не чаще раза в 15 минут.',
  personalOrder: 'Сначала — то, что подходит вам больше.',
  updated: (time: string) => `Обновлено ${time}.`,
  refresh: 'Обновить',
  refreshing: 'Обновляем…',
  demo: 'Демонстрационные данные. Это сохранённые заголовки прошлых дней, а не свежие новости.',
  sourceFailed: (name: string, reason: string) => `${name}: новости не загрузились. ${reason}`,
  sourceLastSuccess: (time: string) => `Последнее обновление: ${time}.`,
  allFailedSaved: (time: string) => `Новости не обновлялись с ${time}. Показаны сохранённые.`,
  allFailed: 'Ни один источник новостей сейчас не отвечает. Попробуйте ещё раз через полминуты.',
  empty: 'Новостей пока нет.',
  more: 'Показать ещё',
  newTab: '(откроется в новой вкладке)',
  marks: { LIKE: 'Интересно', DISLIKE: 'Не интересно' },
  weightChanged: (topic: string, before: number, after: number) =>
    before === after
      ? `${topic}: вес темы не изменился (${signed(after)}).`
      : `${topic}: ${signed(before)} → ${signed(after)}.`,
  reordering: 'Обновляем порядок…',
  reordered: 'Порядок новостей обновлён.',
  undo: 'Отменить',
  why: {
    question: 'Почему эта новость?',
    interest: (topic: string) => `Тема «${topic}» есть в ваших интересах`,
    noInterest: (topic: string) => `Темы «${topic}» нет в ваших интересах`,
    topicWeight: (topic: string) => `Ваши отметки в теме «${topic}»`,
    freshness: 'Свежесть: до +20, через три дня 0',
    feedback: 'Вы отметили эту новость «Не интересно»',
    ageRule: 'Вам меньше 18 лет: новости о происшествиях и преступлениях ниже',
    total: 'Всего баллов',
  },
} as const;
