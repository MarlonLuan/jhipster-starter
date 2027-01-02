import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { IDepartment } from '../department.model';
import { sampleWithFullData, sampleWithNewData, sampleWithPartialData, sampleWithRequiredData } from '../department.test-samples';

import { DepartmentService, DepartmentsService } from './department.service';

const requireRestSample: IDepartment = {
  ...sampleWithRequiredData,
};

describe('Department Service', () => {
  let service: DepartmentService;
  let httpMock: HttpTestingController;
  let expectedResult: IDepartment | IDepartment[] | boolean | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    expectedResult = null;
    service = TestBed.inject(DepartmentService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  describe('Service methods', () => {
    it('should find an element', () => {
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.find('e72f1487-bf87-4c47-8e97-2cce52db762d').subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should send the key of the department as the segments of its url', () => {
      service.find('e72f1487-bf87-4c47-8e97-2cce52db762d').subscribe();

      const req = httpMock.expectOne({ method: 'GET' });
      expect(req.request.url).toContain('e72f1487-bf87-4c47-8e97-2cce52db762d');
    });

    it('should create a Department', () => {
      const entity = { ...sampleWithNewData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.create(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'POST' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should update a Department', () => {
      const entity = { ...sampleWithRequiredData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.update(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'PUT' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should return a list of Department', () => {
      const returnedFromService = { ...requireRestSample };

      const expected = { ...sampleWithRequiredData };

      service.query().subscribe(resp => (expectedResult = resp.body));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush([returnedFromService]);
      expect(expectedResult).toMatchObject([expected]);
    });

    it('should delete a Department', () => {
      service.delete('e72f1487-bf87-4c47-8e97-2cce52db762d').subscribe();

      const requests = httpMock.match({ method: 'DELETE' });
      expect(requests).toHaveLength(1);
    });

    describe('addDepartmentToCollectionIfMissing', () => {
      it('should add a Department to an empty array', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addDepartmentToCollectionIfMissing([], entity);
        expect(expectedResult).toEqual([entity]);
      });

      it('should not add a Department to an array that contains it', () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IDepartment[] = [
          {
            ...entity,
          },
          sampleWithPartialData,
        ];
        expectedResult = service.addDepartmentToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
      });

      it("should add a Department to an array that doesn't contain it", () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IDepartment[] = [sampleWithPartialData];
        expectedResult = service.addDepartmentToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
        expect(expectedResult).toContain(entity);
      });

      it('should add only unique Department to an array', () => {
        const entityArray: IDepartment[] = [sampleWithRequiredData, sampleWithPartialData, sampleWithFullData];
        const entityCollection: IDepartment[] = [sampleWithRequiredData];
        expectedResult = service.addDepartmentToCollectionIfMissing(entityCollection, ...entityArray);
        expect(expectedResult).toHaveLength(3);
      });

      it('should accept varargs', () => {
        const entity = sampleWithRequiredData;
        const entity2 = sampleWithPartialData;
        expectedResult = service.addDepartmentToCollectionIfMissing([], entity, entity2);
        expect(expectedResult).toEqual([entity, entity2]);
      });

      it('should accept null and undefined values', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addDepartmentToCollectionIfMissing([], null, entity, undefined);
        expect(expectedResult).toEqual([entity]);
      });

      it('should return initial array if no Department is added', () => {
        const entityCollection: IDepartment[] = [sampleWithRequiredData];
        expectedResult = service.addDepartmentToCollectionIfMissing(entityCollection, undefined, null);
        expect(expectedResult).toEqual(entityCollection);
      });
    });

    describe('compareDepartment', () => {
      it('should return true if both entities are null', () => {
        const entity1 = null;
        const entity2 = null;

        const compareResult = service.compareDepartment(entity1, entity2);

        expect(compareResult).toBe(true);
      });

      it('should return false if one entity is null', () => {
        const entity1 = { id: 'e72f1487-bf87-4c47-8e97-2cce52db762d' };
        const entity2 = null;

        const compareResult1 = service.compareDepartment(entity1, entity2);
        const compareResult2 = service.compareDepartment(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return false if primaryKey differs', () => {
        const entity1 = { id: 'e72f1487-bf87-4c47-8e97-2cce52db762d' };
        const entity2 = { id: 'c54b4791-0036-4b84-8040-f2c2b23e0727' };

        const compareResult1 = service.compareDepartment(entity1, entity2);
        const compareResult2 = service.compareDepartment(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return true if primaryKey matches', () => {
        const entity1 = { id: 'e72f1487-bf87-4c47-8e97-2cce52db762d' };
        const entity2 = { id: 'e72f1487-bf87-4c47-8e97-2cce52db762d' };

        const compareResult1 = service.compareDepartment(entity1, entity2);
        const compareResult2 = service.compareDepartment(entity2, entity1);

        expect(compareResult1).toBe(true);
        expect(compareResult2).toBe(true);
      });
    });
  });

  describe('DepartmentsService', () => {
    it('should list the departments of the params', async () => {
      const departmentsService = TestBed.inject(DepartmentsService);
      departmentsService.departmentsParams.set({ page: 0 });
      TestBed.tick();

      httpMock.expectOne({ method: 'GET' }).flush([requireRestSample]);

      await vi.waitFor(() => {
        TestBed.tick();
        expect(departmentsService.departments()).toMatchObject([sampleWithRequiredData]);
      });
    });
  });

  afterEach(() => {
    httpMock.verify();
  });
});
