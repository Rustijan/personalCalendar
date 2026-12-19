/**
 * Russian plural forms: 1 год, 2 года, 5 лет, 11 лет, 21 год.
 * Intl.PluralRules knows the Russian rules, so we only supply the words.
 */
const rules = new Intl.PluralRules('ru-RU');

export interface PluralForms {
  /** 1, 21, 101 … */
  one: string;
  /** 2–4, 22–24 … */
  few: string;
  /** 0, 5–20, 25–30 … */
  many: string;
}

export function plural(count: number, forms: PluralForms): string {
  const category = rules.select(count);
  const word = category === 'one' ? forms.one : category === 'few' ? forms.few : forms.many;
  return `${count} ${word}`;
}

export const YEARS: PluralForms = { one: 'год', few: 'года', many: 'лет' };

/** After «из»: из 1 дня, из 2 дней, из 5 дней, из 21 дня. */
export const DAYS_GENITIVE: PluralForms = { one: 'дня', few: 'дней', many: 'дней' };
