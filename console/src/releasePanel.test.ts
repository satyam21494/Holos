import { describe, expect, it } from "vitest";
import { ApiError } from "./api";

describe("ApiError revision conflicts", () => {
  it("recognises a 409 that carries the current revision", () => {
    expect(new ApiError("changed", 409, { currentRevision: 7 }).isRevisionConflict).toBe(true);
  });

  it("does not treat other 409s or other statuses as revision conflicts", () => {
    expect(new ApiError("illegal transition", 409, { detail: "x" }).isRevisionConflict).toBe(false);
    expect(new ApiError("bad", 400, { currentRevision: 7 }).isRevisionConflict).toBe(false);
    expect(new ApiError("offline").isRevisionConflict).toBe(false);
  });
});
