export interface CategoryColor {
  background: string;
  foreground: string;
}

// CSS variable references so each swatch automatically follows the active theme
// (see the --cat-* tokens defined in styles.scss for both light and dark).
const PALETTE: CategoryColor[] = [
  { background: 'var(--cat-blue-bg)', foreground: 'var(--cat-blue-fg)' },
  { background: 'var(--cat-green-bg)', foreground: 'var(--cat-green-fg)' },
  { background: 'var(--cat-red-bg)', foreground: 'var(--cat-red-fg)' },
  { background: 'var(--cat-orange-bg)', foreground: 'var(--cat-orange-fg)' },
  { background: 'var(--cat-purple-bg)', foreground: 'var(--cat-purple-fg)' },
  { background: 'var(--cat-teal-bg)', foreground: 'var(--cat-teal-fg)' },
  { background: 'var(--cat-pink-bg)', foreground: 'var(--cat-pink-fg)' },
  { background: 'var(--cat-neutral-bg)', foreground: 'var(--cat-neutral-fg)' },
];

/** Deterministic so the same category always gets the same color across sessions/pages. */
export function categoryColor(name: string): CategoryColor {
  let hash = 0;
  for (let i = 0; i < name.length; i++) {
    hash = (hash * 31 + name.charCodeAt(i)) >>> 0;
  }
  return PALETTE[hash % PALETTE.length];
}
