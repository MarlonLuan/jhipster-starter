import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ILocation } from '../location.model';
import { sampleWithFullData, sampleWithNewData, sampleWithPartialData, sampleWithRequiredData } from '../location.test-samples';

import { LocationService, LocationsService } from './location.service';

const requireRestSample: ILocation = {
  ...sampleWithRequiredData,
};

describe('Location Service', () => {
  let service: LocationService;
  let httpMock: HttpTestingController;
  let expectedResult: ILocation | ILocation[] | boolean | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    expectedResult = null;
    service = TestBed.inject(LocationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  describe('Service methods', () => {
    it('should find an element', () => {
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.find('469e42cb-716b-406a-b8e0-a82cf8e41cdc').subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should send the key of the location as the segments of its url', () => {
      service.find('469e42cb-716b-406a-b8e0-a82cf8e41cdc').subscribe();

      const req = httpMock.expectOne({ method: 'GET' });
      expect(req.request.url).toContain('469e42cb-716b-406a-b8e0-a82cf8e41cdc');
    });

    it('should create a Location', () => {
      const location = { ...sampleWithNewData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.create(location).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'POST' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should update a Location', () => {
      const location = { ...sampleWithRequiredData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.update(location).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'PUT' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should return a list of Location', () => {
      const returnedFromService = { ...requireRestSample };

      const expected = { ...sampleWithRequiredData };

      service.query().subscribe(resp => (expectedResult = resp.body));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush([returnedFromService]);
      expect(expectedResult).toMatchObject([expected]);
    });

    it('should delete a Location', () => {
      service.delete('469e42cb-716b-406a-b8e0-a82cf8e41cdc').subscribe();

      const requests = httpMock.match({ method: 'DELETE' });
      expect(requests).toHaveLength(1);
    });

    describe('addLocationToCollectionIfMissing', () => {
      it('should add a Location to an empty array', () => {
        const location: ILocation = sampleWithRequiredData;
        expectedResult = service.addLocationToCollectionIfMissing([], location);
        expect(expectedResult).toEqual([location]);
      });

      it('should not add a Location to an array that contains it', () => {
        const location: ILocation = sampleWithRequiredData;
        const locationCollection: ILocation[] = [
          {
            ...location,
          },
          sampleWithPartialData,
        ];
        expectedResult = service.addLocationToCollectionIfMissing(locationCollection, location);
        expect(expectedResult).toHaveLength(2);
      });

      it("should add a Location to an array that doesn't contain it", () => {
        const location: ILocation = sampleWithRequiredData;
        const locationCollection: ILocation[] = [sampleWithPartialData];
        expectedResult = service.addLocationToCollectionIfMissing(locationCollection, location);
        expect(expectedResult).toHaveLength(2);
        expect(expectedResult).toContain(location);
      });

      it('should add only unique Location to an array', () => {
        const locationArray: ILocation[] = [sampleWithRequiredData, sampleWithPartialData, sampleWithFullData];
        const locationCollection: ILocation[] = [sampleWithRequiredData];
        expectedResult = service.addLocationToCollectionIfMissing(locationCollection, ...locationArray);
        expect(expectedResult).toHaveLength(3);
      });

      it('should accept varargs', () => {
        const location: ILocation = sampleWithRequiredData;
        const location2: ILocation = sampleWithPartialData;
        expectedResult = service.addLocationToCollectionIfMissing([], location, location2);
        expect(expectedResult).toEqual([location, location2]);
      });

      it('should accept null and undefined values', () => {
        const location: ILocation = sampleWithRequiredData;
        expectedResult = service.addLocationToCollectionIfMissing([], null, location, undefined);
        expect(expectedResult).toEqual([location]);
      });

      it('should return initial array if no Location is added', () => {
        const locationCollection: ILocation[] = [sampleWithRequiredData];
        expectedResult = service.addLocationToCollectionIfMissing(locationCollection, undefined, null);
        expect(expectedResult).toEqual(locationCollection);
      });
    });

    describe('compareLocation', () => {
      it('should return true if both entities are null', () => {
        const entity1 = null;
        const entity2 = null;

        const compareResult = service.compareLocation(entity1, entity2);

        expect(compareResult).toBe(true);
      });

      it('should return false if one entity is null', () => {
        const entity1 = { id: '469e42cb-716b-406a-b8e0-a82cf8e41cdc' };
        const entity2 = null;

        const compareResult1 = service.compareLocation(entity1, entity2);
        const compareResult2 = service.compareLocation(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return false if primaryKey differs', () => {
        const entity1 = { id: '469e42cb-716b-406a-b8e0-a82cf8e41cdc' };
        const entity2 = { id: 'a63537fe-865d-41e2-bc62-b6de781e4f03' };

        const compareResult1 = service.compareLocation(entity1, entity2);
        const compareResult2 = service.compareLocation(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return true if primaryKey matches', () => {
        const entity1 = { id: '469e42cb-716b-406a-b8e0-a82cf8e41cdc' };
        const entity2 = { id: '469e42cb-716b-406a-b8e0-a82cf8e41cdc' };

        const compareResult1 = service.compareLocation(entity1, entity2);
        const compareResult2 = service.compareLocation(entity2, entity1);

        expect(compareResult1).toBe(true);
        expect(compareResult2).toBe(true);
      });
    });
  });

  describe('LocationsService', () => {
    it('should list the locations of the params', async () => {
      const locationsService = TestBed.inject(LocationsService);
      locationsService.locationsParams.set({ page: 0 });
      TestBed.tick();

      httpMock.expectOne({ method: 'GET' }).flush([requireRestSample]);

      await vi.waitFor(() => {
        TestBed.tick();
        expect(locationsService.locations()).toMatchObject([sampleWithRequiredData]);
      });
    });
  });

  afterEach(() => {
    httpMock.verify();
  });
});
