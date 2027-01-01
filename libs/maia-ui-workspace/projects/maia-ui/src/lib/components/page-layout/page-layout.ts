import {Component, Input, ChangeDetectionStrategy} from '@angular/core';

/**
 * The frame of a page: its title, its buttons and its content.
 *
 * Buttons go in a direct child with the class `maia-page-actions`. It is shown between the title and the content.
 */
@Component({
  selector: 'maia-page-layout',
  standalone: true,
  host: {class: 'maia-page'},
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './page-layout.html'
})
export class PageLayout {

  @Input() pageTitle!: string;
  @Input() dataPageId?: string;

}
