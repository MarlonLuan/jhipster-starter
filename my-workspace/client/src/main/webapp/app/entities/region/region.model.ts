export interface IRegion {
  id: string;
  regionName?: string | null;
}

// The fields of the id of the region, which identify it.
export type RegionKey = Pick<IRegion, 'id'>;

export type NewRegion = Omit<IRegion, 'id'> & { id: null };
