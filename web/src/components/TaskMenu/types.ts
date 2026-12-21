export interface TaskMenuItem {
  version?: number;
  total?: number;
  id: string;
  title: string;
  icon?: string;
  count?: number;
  color?: string;
  created?: string;
}
export interface TaskMenuSection {
  id: string;
  title: string;
  description: string;
  items: TaskMenuItem[];
}
export interface TaskMenuData {
  shortcuts: TaskMenuItem[];
  sections: TaskMenuSection[];
  archive: TaskMenuItem[];
}

export type CollectionKind = "lists" | "tags";
