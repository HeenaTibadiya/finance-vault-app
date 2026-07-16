function easeOutCubic(t: number): number {
  return 1 - Math.pow(1 - t, 3);
}

/** Animates a numeric value from 0 to `target`, invoking `onTick` on every frame. */
export function animateCount(target: number, durationMs: number, onTick: (value: number) => void): void {
  const start = performance.now();

  function step(now: number): void {
    const elapsed = now - start;
    const progress = Math.min(1, elapsed / durationMs);
    onTick(target * easeOutCubic(progress));

    if (progress < 1) {
      requestAnimationFrame(step);
    }
  }

  requestAnimationFrame(step);
}
