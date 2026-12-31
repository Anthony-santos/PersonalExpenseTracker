import { formatNumber } from '@angular/common';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { App } from './layout/app';
import { appConfig } from './app.config';

describe('App', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: appConfig.providers,
    });
  });

  it('uses Brazilian Portuguese number formatting', () => {
    const locale = TestBed.inject(LOCALE_ID);
    expect(locale).toBe('pt-BR');
    expect(formatNumber(1234.56, locale)).toBe('1.234,56');
  });

  it('renders the lazy home page in the layout', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/');
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toBe('Controle de despesas pessoais');
  });

  it('offers a way home for unknown routes', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/missing');
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('h1')?.textContent).toBe('Página não encontrada');
    expect(page.querySelector('a')?.getAttribute('href')).toBe('/');
    page.querySelector('a')!.click();
    await fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/');
    expect(page.querySelector('h1')?.textContent).toBe('Controle de despesas pessoais');
  });
});
