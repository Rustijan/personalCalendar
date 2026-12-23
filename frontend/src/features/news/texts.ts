/** All visible texts of the news tile. */
export const newsTexts = {
  title: 'Новости',
  loading: 'Загружаем новости…',
  alwaysCurrent: 'Новости не зависят от дня, выбранного в календаре. Источники опрашиваются не чаще раза в 15 минут.',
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
} as const;
