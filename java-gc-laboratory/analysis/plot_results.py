"""Build charts and a Markdown report from result directories."""

from __future__ import annotations

import argparse
import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt


def _experiments(task_dir: Path) -> list[Path]:
    if not task_dir.exists():
        return []
    return sorted(path for path in task_dir.iterdir() if path.is_dir())


def write_report(task: str, results: Path) -> Path:
    task_dir = results / f"task-{task}"
    task_dir.mkdir(parents=True, exist_ok=True)
    lines = [
        f"# Task {task} report",
        "",
        "Values below are read from experiment artifacts. Missing metrics are reported as n/a.",
        "A rising heap-used sample between collections is not used as the only evidence of a leak.",
        "",
    ]
    for experiment in _experiments(task_dir):
        result_file = experiment / "experiment-result.json"
        lines.append(f"## {experiment.name}")
        if not result_file.exists():
            lines.append("")
            lines.append("No experiment-result.json.")
            lines.append("")
            continue
        payload = json.loads(result_file.read_text())
        lines.append("")
        lines.append(f"- status: {payload.get('status', 'n/a')}")
        metrics = payload.get("metrics") or {}
        unavailable = payload.get("unavailableMetrics") or []
        if not metrics:
            lines.append("- metrics: n/a")
        for name, value in metrics.items():
            rendered = "n/a" if value is None else value
            lines.append(f"- {name}: {rendered}")
        for name in unavailable:
            lines.append(f"- {name}: n/a (unavailable)")
        lines.append("")
        chart = experiment / "charts" / "status.txt"
        chart.parent.mkdir(parents=True, exist_ok=True)
        chart.write_text(str(payload.get("status", "n/a")) + "\n")
        if metrics:
            names = [key for key, value in metrics.items() if isinstance(value, (int, float)) and not isinstance(value, bool)]
            if names:
                figure, axis = plt.subplots(figsize=(8, 3))
                axis.bar(names, [metrics[name] for name in names])
                axis.set_title(experiment.name)
                figure.tight_layout()
                figure.savefig(experiment / "charts" / "metrics.png")
                plt.close(figure)
    report = task_dir / "report.md"
    if not _experiments(task_dir):
        lines.append("No experiments have been recorded yet.")
        lines.append("")
    report.write_text("\n".join(lines))
    return report


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--task", required=True)
    parser.add_argument("--results", default="results")
    args = parser.parse_args()
    task = f"{int(args.task):02d}"
    path = write_report(task, Path(args.results))
    print(path)


if __name__ == "__main__":
    main()
