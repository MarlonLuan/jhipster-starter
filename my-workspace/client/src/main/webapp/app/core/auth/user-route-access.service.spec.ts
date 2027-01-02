import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot } from '@angular/router';

import { provideTranslateService } from '@ngx-translate/core';
import { Observable, firstValueFrom, of } from 'rxjs';

import { Account } from './account.model';
import { AccountService } from './account.service';
import { AuthServerProvider } from './auth-session.service';
import { StateStorageService } from './state-storage.service';
import { userRouteAccessService } from './user-route-access.service';

const account: Account = {
  activated: true,
  authorities: ['ROLE_USER'],
  email: 'user@localhost',
  firstName: 'first',
  langKey: 'en',
  lastName: 'last',
  login: 'user',
  imageUrl: null,
};

describe('userRouteAccessService', () => {
  const access = (identity: Account | null, authorities?: string[]): Promise<unknown> => {
    const accountService = TestBed.inject(AccountService);
    accountService.authenticate(identity);
    vi.spyOn(accountService, 'identity').mockReturnValue(of(identity));
    const route = { data: { authorities } } as unknown as ActivatedRouteSnapshot;
    const state = { url: '/admin/logs' } as RouterStateSnapshot;
    return firstValueFrom(TestBed.runInInjectionContext(() => userRouteAccessService(route, state)) as Observable<unknown>);
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideTranslateService(), provideHttpClientTesting()],
    });
    TestBed.inject(StateStorageService).clearUrl();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('should open a route without authorities to an authenticated user', async () => {
    expect(await access(account)).toBe(true);
    expect(await access(account, [])).toBe(true);
  });

  it('should open a route to a user with one of its authorities', async () => {
    expect(await access(account, ['ROLE_ADMIN', 'ROLE_USER'])).toBe(true);
  });

  it('should refuse a user without the authorities of the route', async () => {
    const error = vi.spyOn(console, 'error').mockImplementation(() => undefined);

    expect(await access(account, ['ROLE_ADMIN'])).toEqual(TestBed.inject(Router).parseUrl('/accessdenied'));
    expect(error).toHaveBeenCalledWith(expect.any(String), ['ROLE_ADMIN']);
  });

  it('should not log the authorities of the route in production', async () => {
    const error = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    vi.stubGlobal('ngDevMode', false);

    expect(await access(account, ['ROLE_ADMIN'])).toEqual(TestBed.inject(Router).parseUrl('/accessdenied'));
    expect(error).not.toHaveBeenCalled();
  });

  it('should send an anonymous user to the login, and keep the route', async () => {
    const login = vi.spyOn(TestBed.inject(AuthServerProvider), 'login').mockImplementation(() => undefined);

    expect(await access(null, ['ROLE_ADMIN'])).toBe(false);
    expect(login).toHaveBeenCalled();
    expect(TestBed.inject(StateStorageService).getUrl()).toBe('/admin/logs');
  });
});
