import type { FitViewOptions } from "@xyflow/react";

export const CANVAS_MIN_ZOOM = 0.05;
export const CANVAS_MAX_ZOOM = 2;
export const CANVAS_ZOOM_PRESETS = [5, 10, 25, 50, 75, 100, 150, 200];

export const CANVAS_FIT_OPTIONS: FitViewOptions = {
  minZoom: CANVAS_MIN_ZOOM,
  maxZoom: 1,
  padding: 0.2,
};
