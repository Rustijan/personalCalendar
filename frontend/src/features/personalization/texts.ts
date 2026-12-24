import { plural } from '../../shared/lib/plural';

/** 15 → "+15", -15 → "−15" (a real minus sign), 0 → "0". */
export function signed(points: number): string {
  return points > 0 ? `+${points}` : points < 0 ? `−${-points}` : '0';
}

/** All visible texts of the personalization panel. */
export const personalizationTexts = {
  title: 'Подстройка новостей',
  intro:
    'Порядок считается по открытой формуле: интересы, ваши отметки и свежесть. Баллы каждой новости видны под вопросом «Почему эта новость?».',
  loading: 'Загружаем настройки…',
  interests: 'Интересы (+40 каждой новости по теме)',
  noInterests: 'Не выбраны. Их можно указать в профиле.',
  learned: 'Что изменили ваши отметки',
  noMarks: 'Отметок пока нет. Нажмите «Интересно» или «Не интересно» под любой новостью.',
  topicMarks: (likes: number, dislikes: number) => `Интересно: ${likes}, не интересно: ${dislikes}`,
  totalMarks: (likes: number, dislikes: number) =>
    `Всего ${plural(likes + dislikes, { one: 'отметка', few: 'отметки', many: 'отметок' })}: интересно — ${likes}, не интересно — ${dislikes}.`,
  rule: '«Интересно» даёт теме +10, «Не интересно» −15. Вес темы — от −45 до +30.',
  reset: 'Сбросить подстройку',
  confirmReset: 'Удалить все отметки и веса тем? Отменить это нельзя. Интересы и профиль останутся.',
  confirm: 'Сбросить',
  resetting: 'Сбрасываем…',
  cancel: 'Отмена',
  resetDone: 'Отметки и веса удалены. Новости снова подбираются по интересам и свежести.',
} as const;
