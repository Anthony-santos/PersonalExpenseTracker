import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { appConfig } from '../app.config';
import { API_BASE_URL } from './api';

describe('API configuration', () => {
  it('uses the versioned same-origin path without embedding credentials', () => {
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpClient);
    const requests = TestBed.inject(HttpTestingController);
    http.get(`${API_BASE_URL}/users/me`).subscribe();
    const request = requests.expectOne({ method: 'GET', url: '/api/v1/users/me' });
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
    requests.verify();
  });
});
