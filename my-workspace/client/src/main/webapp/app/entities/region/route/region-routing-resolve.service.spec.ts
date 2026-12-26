import { beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, ActivatedRouteSnapshot, Router, convertToParamMap } from '@angular/router';

import { lastValueFrom, of, throwError } from 'rxjs';

import { RegionService } from '../service/region.service';

import regionResolve from './region-routing-resolve.service';

describe('Region routing resolve service', () => {
  let mockRouter: Router;
  let mockActivatedRouteSnapshot: ActivatedRouteSnapshot;
  let service: RegionService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({}),
            },
          },
        },
      ],
    });
    mockRouter = TestBed.inject(Router);
    vi.spyOn(mockRouter, 'navigate');
    mockActivatedRouteSnapshot = TestBed.inject(ActivatedRoute).snapshot;
    service = TestBed.inject(RegionService);
  });

  describe('resolve', () => {
    it('should return IRegion returned by find', async () => {
      // GIVEN
      service.find = vi.fn(() => of({ id: '1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6' }));
      mockActivatedRouteSnapshot.params = { id: '1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6' };

      // WHEN
      await new Promise<void>(resolve => {
        TestBed.runInInjectionContext(() => {
          regionResolve(mockActivatedRouteSnapshot).subscribe({
            next(result) {
              // THEN
              expect(service.find).toHaveBeenCalledWith('1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6');
              expect(result).toEqual({ id: '1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6' });
              resolve();
            },
          });
        });
      });
    });

    it('should return null if id is not provided', async () => {
      // GIVEN
      service.find = vi.fn();
      mockActivatedRouteSnapshot.params = {};

      // WHEN
      await new Promise<void>(resolve => {
        TestBed.runInInjectionContext(() => {
          regionResolve(mockActivatedRouteSnapshot).subscribe({
            next(result) {
              // THEN
              expect(service.find).not.toHaveBeenCalled();
              expect(result).toBeNull();
              resolve();
            },
          });
        });
      });
    });

    it('should route to 404 page if data not found in server', async () => {
      // GIVEN
      vi.spyOn(service, 'find').mockReturnValue(throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' })));
      mockActivatedRouteSnapshot.params = { id: '1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6' };

      // WHEN
      await TestBed.runInInjectionContext(async () => {
        await expect(lastValueFrom(regionResolve(mockActivatedRouteSnapshot))).rejects.toThrow('no elements in sequence');
        // THEN
        expect(service.find).toHaveBeenCalledWith('1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6');
        expect(mockRouter.navigate).toHaveBeenCalledWith(['404']);
      });
    });

    it('should route to error page if server returns an error other than 404', async () => {
      // GIVEN
      vi.spyOn(service, 'find').mockReturnValue(
        throwError(() => new HttpErrorResponse({ status: 500, statusText: 'Internal Server Error' })),
      );
      mockActivatedRouteSnapshot.params = { id: '1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6' };

      // WHEN
      await TestBed.runInInjectionContext(async () => {
        await expect(lastValueFrom(regionResolve(mockActivatedRouteSnapshot))).rejects.toThrow('no elements in sequence');
        // THEN
        expect(service.find).toHaveBeenCalledWith('1ecde3bf-dd1f-4d49-8a3d-4407d415f7b6');
        expect(mockRouter.navigate).toHaveBeenCalledWith(['error']);
      });
    });
  });
});
