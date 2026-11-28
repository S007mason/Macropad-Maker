import cadquery as cq


def export_stl(wp, path, tol=0.05, ang=0.1):
    cq.exporters.export(wp, str(path), exportType="STL", tolerance=tol, angularTolerance=ang)
