import { matchesSearch, normalizeForSearch } from './table-search';

describe('Search', () => {
  it('ignores case and accents', () => {
    expect(normalizeForSearch('Éric DUPONT')).toBe('eric dupont');
    expect(matchesSearch(['Éric', 'Dupont'], 'eric')).toBe(true);
  });

  it('matches part of a word', () => {
    expect(matchesSearch(['Dupont'], 'dup')).toBe(true);
    expect(matchesSearch(['Dupont'], 'pon')).toBe(true);
  });

  it('keeps a row only when every word appears, in any Column', () => {
    expect(matchesSearch(['Jean', 'Dupont', 'Lyon'], 'jean lyon')).toBe(true);
    expect(matchesSearch(['Jean', 'Dupont', 'Paris'], 'jean lyon')).toBe(false);
  });

  it('does not join two cells into one word', () => {
    expect(matchesSearch(['Jean', 'Dupont'], 'jeandupont')).toBe(false);
  });

  it('keeps every row when the Search is blank', () => {
    expect(matchesSearch(['Jean'], '')).toBe(true);
    expect(matchesSearch(['Jean'], '   ')).toBe(true);
  });
});
