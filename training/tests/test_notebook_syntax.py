import ast
import json
import unittest
from pathlib import Path


NOTEBOOKS_DIR = Path(__file__).resolve().parents[1] / "notebooks"


def python_source_without_magics(source):
    cleaned = []
    for line in source.splitlines():
        stripped = line.lstrip()
        if stripped.startswith("%%"):
            continue
        if stripped.startswith(("%", "!")):
            cleaned.append("")
        else:
            cleaned.append(line)
    return "\n".join(cleaned)


class NotebookSyntaxTests(unittest.TestCase):
    def test_notebook_code_cells_are_valid_python(self):
        notebooks = sorted(NOTEBOOKS_DIR.glob("*.ipynb"))
        self.assertTrue(notebooks, "No training notebooks found")

        for notebook_path in notebooks:
            with self.subTest(notebook=notebook_path.name):
                notebook = json.loads(notebook_path.read_text(encoding="utf-8"))
                self.assertEqual(notebook.get("nbformat"), 4)
                for cell_index, cell in enumerate(notebook.get("cells", [])):
                    if cell.get("cell_type") != "code":
                        continue
                    source = "".join(cell.get("source", []))
                    ast.parse(
                        python_source_without_magics(source),
                        filename=f"{notebook_path.name}:cell-{cell_index}"
                    )


if __name__ == "__main__":
    unittest.main()
