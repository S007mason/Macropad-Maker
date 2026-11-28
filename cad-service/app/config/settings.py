import os

MAX_KEYS = int(os.getenv("CAD_MAX_KEYS", "120"))
MAX_DIMENSION_MM = float(os.getenv("CAD_MAX_DIMENSION_MM", "600"))
MIN_WALL_MM = 1.2
