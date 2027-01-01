import {Component} from '@angular/core';
import {TestBed} from '@angular/core/testing';
import {PageLayout} from './page-layout';

@Component({
  imports: [PageLayout],
  template: `
    <maia-page-layout pageTitle="Airports" dataPageId="airport_view">
      <p id="content">Content</p>
      <div class="maia-page-actions"><button>Edit</button></div>
    </maia-page-layout>
  `
})
class Host {}

describe('PageLayout', () => {
  const page = () => {
    const fixture = TestBed.createComponent(Host);
    fixture.detectChanges();
    return fixture.nativeElement.querySelector('maia-page-layout') as HTMLElement;
  };

  it('has the classes of the Styling contract', () => {
    expect(page().classList).toContain('maia-page');
    expect(page().querySelector('.maia-page-title')?.textContent).toBe('Airports');
    expect(page().querySelector('.maia-page-content #content')).not.toBeNull();
  });

  it('puts the actions between the title and the content, wherever they are written', () => {
    expect(Array.from(page().children).map(e => e.className)).toEqual([
      'maia-page-title', 'maia-page-actions', 'maia-page-content'
    ]);
  });

  it('has the page id on the title', () => {
    expect(page().querySelector('.maia-page-title')?.getAttribute('data-page-id')).toBe('airport_view');
  });
});
