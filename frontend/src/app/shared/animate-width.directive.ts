import { Directive, ElementRef, Input, OnChanges } from '@angular/core';

/**
 * Renders the host element at 0% width/height, then transitions to the target percent on the
 * next frame so the browser has something to animate from. Pair with a CSS `transition`.
 */
@Directive({
  selector: '[appAnimateWidth]',
  standalone: true,
})
export class AnimateWidthDirective implements OnChanges {
  @Input('appAnimateWidth') targetPercent = 0;
  @Input() animateAxis: 'width' | 'height' = 'width';

  constructor(private el: ElementRef<HTMLElement>) {}

  ngOnChanges(): void {
    const style = this.el.nativeElement.style;
    style[this.animateAxis] = '0%';
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        style[this.animateAxis] = `${this.targetPercent}%`;
      });
    });
  }
}
