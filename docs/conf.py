"""Settings of the documentation website. docs/how-to.md explains how to build it."""

project = "Widget Overlay"
author = "nikipoatgit"
html_show_copyright = False

extensions = ["myst_parser", "sphinxcontrib.mermaid"]
myst_heading_anchors = 3
myst_fence_as_directive = ["mermaid"]
root_doc = "docs/index"
include_patterns = ["docs/*.md", "docs/modules/*.md", "CONTRIBUTING.md", "CHANGELOG.md"]
exclude_patterns = ["docs/_build"]

html_theme = "sphinx_rtd_theme"
html_extra_path = ["index.html"]  # sends visitors of the bare address to the home page
html_static_path = ["style.css"]
html_css_files = ["style.css"]
html_context = {
    "display_github": True,
    "github_user": "nikipoatgit",
    "github_repo": "widget-overlay",
    "github_version": "main",
    "conf_py_path": "/",
}
