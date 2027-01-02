import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { IJob } from '../job.model';
import { sampleWithFullData, sampleWithNewData, sampleWithPartialData, sampleWithRequiredData } from '../job.test-samples';

import { JobService, JobsService } from './job.service';

const requireRestSample: IJob = {
  ...sampleWithRequiredData,
};

describe('Job Service', () => {
  let service: JobService;
  let httpMock: HttpTestingController;
  let expectedResult: IJob | IJob[] | boolean | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    expectedResult = null;
    service = TestBed.inject(JobService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  describe('Service methods', () => {
    it('should find an element', () => {
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.find('fe5fddd6-1eb2-44f0-b155-6defcd44ea6c').subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should send the key of the job as the segments of its url', () => {
      service.find('fe5fddd6-1eb2-44f0-b155-6defcd44ea6c').subscribe();

      const req = httpMock.expectOne({ method: 'GET' });
      expect(req.request.url).toContain('fe5fddd6-1eb2-44f0-b155-6defcd44ea6c');
    });

    it('should create a Job', () => {
      const entity = { ...sampleWithNewData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.create(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'POST' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should update a Job', () => {
      const entity = { ...sampleWithRequiredData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.update(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'PUT' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should return a list of Job', () => {
      const returnedFromService = { ...requireRestSample };

      const expected = { ...sampleWithRequiredData };

      service.query().subscribe(resp => (expectedResult = resp.body));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush([returnedFromService]);
      expect(expectedResult).toMatchObject([expected]);
    });

    it('should delete a Job', () => {
      service.delete('fe5fddd6-1eb2-44f0-b155-6defcd44ea6c').subscribe();

      const requests = httpMock.match({ method: 'DELETE' });
      expect(requests).toHaveLength(1);
    });

    describe('addJobToCollectionIfMissing', () => {
      it('should add a Job to an empty array', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addJobToCollectionIfMissing([], entity);
        expect(expectedResult).toEqual([entity]);
      });

      it('should not add a Job to an array that contains it', () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IJob[] = [
          {
            ...entity,
          },
          sampleWithPartialData,
        ];
        expectedResult = service.addJobToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
      });

      it("should add a Job to an array that doesn't contain it", () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IJob[] = [sampleWithPartialData];
        expectedResult = service.addJobToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
        expect(expectedResult).toContain(entity);
      });

      it('should add only unique Job to an array', () => {
        const entityArray: IJob[] = [sampleWithRequiredData, sampleWithPartialData, sampleWithFullData];
        const entityCollection: IJob[] = [sampleWithRequiredData];
        expectedResult = service.addJobToCollectionIfMissing(entityCollection, ...entityArray);
        expect(expectedResult).toHaveLength(3);
      });

      it('should accept varargs', () => {
        const entity = sampleWithRequiredData;
        const entity2 = sampleWithPartialData;
        expectedResult = service.addJobToCollectionIfMissing([], entity, entity2);
        expect(expectedResult).toEqual([entity, entity2]);
      });

      it('should accept null and undefined values', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addJobToCollectionIfMissing([], null, entity, undefined);
        expect(expectedResult).toEqual([entity]);
      });

      it('should return initial array if no Job is added', () => {
        const entityCollection: IJob[] = [sampleWithRequiredData];
        expectedResult = service.addJobToCollectionIfMissing(entityCollection, undefined, null);
        expect(expectedResult).toEqual(entityCollection);
      });
    });

    describe('compareJob', () => {
      it('should return true if both entities are null', () => {
        const entity1 = null;
        const entity2 = null;

        const compareResult = service.compareJob(entity1, entity2);

        expect(compareResult).toBe(true);
      });

      it('should return false if one entity is null', () => {
        const entity1 = { id: 'fe5fddd6-1eb2-44f0-b155-6defcd44ea6c' };
        const entity2 = null;

        const compareResult1 = service.compareJob(entity1, entity2);
        const compareResult2 = service.compareJob(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return false if primaryKey differs', () => {
        const entity1 = { id: 'fe5fddd6-1eb2-44f0-b155-6defcd44ea6c' };
        const entity2 = { id: 'ee3221b5-0074-405f-9c0c-4e29fb63663c' };

        const compareResult1 = service.compareJob(entity1, entity2);
        const compareResult2 = service.compareJob(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return true if primaryKey matches', () => {
        const entity1 = { id: 'fe5fddd6-1eb2-44f0-b155-6defcd44ea6c' };
        const entity2 = { id: 'fe5fddd6-1eb2-44f0-b155-6defcd44ea6c' };

        const compareResult1 = service.compareJob(entity1, entity2);
        const compareResult2 = service.compareJob(entity2, entity1);

        expect(compareResult1).toBe(true);
        expect(compareResult2).toBe(true);
      });
    });
  });

  describe('JobsService', () => {
    it('should list the jobs of the params', async () => {
      const jobsService = TestBed.inject(JobsService);
      jobsService.jobsParams.set({ page: 0 });
      TestBed.tick();

      httpMock.expectOne({ method: 'GET' }).flush([requireRestSample]);

      await vi.waitFor(() => {
        TestBed.tick();
        expect(jobsService.jobs()).toMatchObject([sampleWithRequiredData]);
      });
    });
  });

  afterEach(() => {
    httpMock.verify();
  });
});
