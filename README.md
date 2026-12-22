# jpm extension template

A minimal [jpm](https://github.com/java-package-manager/jpm) extension, `jpm hello`, to start a new one from.
It greets every module of the project it runs in, which shows the parts every extension has:

- **The manifest** (`project.jsonc`): an extension is a jpm project with an `"extension"` block, which jpm
  reads when it installs the extension, without running it. It names the extension (`"id"`), its commands, what
  each runs, the arguments and options each takes, and the checks it adds to `jpm check`; jpm checks every call
  against it before anything runs, completes it in shells and IDEs (the `extensions/list` request of the jpm
  protocol), and passes the extension only what it declared.
- **Talking to jpm** (`src/dev/example/hello/Main.java`): jpm runs the extension with `JPM_EXE` (the jpm to
  call back) and `JPM_PROJECT_DIR`, `JPM_MODULE_DIR`, `JPM_MANIFEST`, `JPM_CONFIG` set. The extension asks
  that jpm about the project with jpm's client, `dev.jpm:jpm-api` (`JpmClient`, `jpm api`), and never reads
  `project.jsonc` itself.
- **Settings**: an extension reads its settings from a file of its own next to the user's `project.jsonc`,
  such as `jpm-hello.jsonc` (in `JPM_PROJECT_DIR`, and in `JPM_MODULE_DIR` for a module's), as jpm-format and
  maven-publish do. `project.jsonc` holds none: its `"extensions"` declares extensions only, and jpm rejects
  anything else there. `JPM_CONFIG` carries the module's manifest as JSON.

## The manifest

This template's, in `project.jsonc` (needs jpm 0.23.0 or newer):

```jsonc
"extension": {
  "id": "java-package-manager/jpm-extension-template",
  "description": "Say hello to every module",
  "commands": {
    "hello": {
      "description": "Print a greeting for every module of the project",
      "run": ["java:dev.example.hello.Main"],
      "requires": ["build"],
      "arguments": [
        { "name": "module", "description": "Modules to greet (default: every module)", "repeatable": true, "required": false }
      ],
      "options": {
        "--name": { "argument": "name", "description": "Who says hello (default: jpm)" },
        "--json": { "description": "Print the greetings as JSON" }
      }
    }
  }
}
```

- **`"id"`** (required): `<owner>/<name>`, unique. jpm names the extension by it in messages and in `"breaks"`,
  and `ext:<name>/...` dependencies by its last part.
- **The command's name is free.** `hello` is not derived from the repository or the artifact (`"name"`): any
  name works, as long as it is not a built-in jpm command, another installed extension's command or an alias.
  A command may have subcommands, named with a space (`"hello world"`), each with its own `"run"`.
- **`"run"`**: what jpm starts, followed by the call's arguments and options. `java:<class>` runs a class of the
  extension with its JDK and classpath; fixed arguments after it can pick a subcommand
  (`["java:dev.example.hello.Main", "world"]`). Instead of `java:`, the first element can be a script or a
  prebuilt binary of the extension (`bin/hello-{os}-{arch}`) or a program on `PATH`.
- **`"requires"`**: built-in commands jpm runs once before, such as `"build"` or `"build --bundle"`. `hello`
  requires `build` to show it; drop it when a command does not need a built project.
- **`"arguments"`**: values without a flag, in order (`jpm hello core app`), with `"repeatable"` and
  `"required"`.
- **`"options"`**: `--name` takes a value, whose kind `"argument"` names: `module` (jpm completes the
  workspace's modules), `file`, `dir`, or any other word, shown as the value's name (`name` here). An option
  without `"argument"` is a flag (`--json`). `"repeatable": true` allows it more than once.

What the template does not use:

- **`"aliases"`**: other names for a command, which several extensions may share: `jpm publish` runs
  maven-publish and mc-publish alike, one after another (`"parallel": true` lets them run at the same time with
  `jpm publish --parallel`). An alias takes options only, and each extension gets only the options it declared.
- **`"breaks"`**: on a command or an option, ids of extensions it must not share an alias with; jpm leaves
  this extension out of that alias and warns once.
- **`"after"`**: runs something after a built-in command succeeded, by the command's name as a project's
  `"hooks"` take it: `"after": { "test": ["java:dev.example.hello.Verify"] }`. Its failure fails the command.
- **`"resolve"`**: makes the extension a source of `ext:<name>/<dependency>` dependencies; jpm runs it with
  `<dependency> <version>` and reads the JSON it prints.
- **`"scope"`**: where the extension can be used: `"project"` (only in a project that declares it), `"global"` (only
  with `jpm add -g` and `jpm x`) or `"any"`, the default. It needs jpm 0.36 or newer.
- **`"checks"`**: checks `jpm check` runs, each with a `"description"` and a `"run"` of the same form.

## Make it yours

1. Create a repository from this template, named as you like.
2. In `project.jsonc`, change `name`, `group`, `description`, `main` and the `"extension"` block (its `"id"`,
   commands and each command's `"run"`); move `src/dev/example/hello` (and the test) to your package.
3. Keep the manifest in step with what `main` accepts: jpm passes the extension only what it declares, and
   `MainTest` checks that `main` accepts every option it lists.

## Use it

```sh
jpm add github:<you>/<repository>      # declare it in a project (pinned in project.lock)
jpm hello                               # its command, whatever the repository is called
jpm x github:<you>/<repository>        # or run it once, without declaring it (jpm 0.36 or newer)
```

jpm installs Git extensions from their tags: tag a release with the version in `project.jsonc` (`0.1.0`), and
`jpm add` picks the newest tag.

## Develop

```sh
jpm check     # every check (jpm-format's formatting and lint among them), then the tests, as CI runs them
jpm format    # format the sources with jpm-format
jpm build
JPM_EXE=jpm JPM_PROJECT_DIR=/path/to/a/project jpm start -- --name you
```
