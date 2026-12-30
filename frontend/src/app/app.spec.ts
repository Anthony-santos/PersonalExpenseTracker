import { formatNumber } from '@angular/common';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { App } from './app';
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

  it('should render title', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('h1')?.textContent).toBe('Controle de despesas pessoais');
  });
});
