/** All visible texts of the calendar. */
export const calendarTexts = {
  title: 'Календарь',
  weekdays: ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'],
  previousMonth: 'Предыдущий месяц',
  nextMonth: 'Следующий месяц',
  today: 'Сегодня',
  todayLabel: 'сегодня',
  selected: 'Выбран день:',
  progress: (completed: number, total: number) => `выполнено ${completed} из ${total}`,
  legendAll: 'всё выполнено',
  legendSome: 'часть выполнена',
  loadError: 'Не удалось загрузить отметки.',
  retry: 'Повторить',
} as const;
