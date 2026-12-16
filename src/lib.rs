// Fixed-step platform simulation. Positions and box half-extents in world metres.
use std::cell::RefCell;
const DT: f32 = 1.0 / 60.0;
const PLAYER: u8 = 1;
const WALL: u8 = 2;
const PICKUP: u8 = 3;
const GOAL: u8 = 4;
const DANGER: u8 = 5;
const BODY: u8 = 6;
#[derive(Clone, Copy, Default)]
struct Entity {
    p: [f32; 3],
    home: [f32; 3],
    size: [f32; 3],
    vel: [f32; 3],
    role: u8,
    alive: bool,
    coyote: u8,
}
#[derive(Default)]
struct World {
    list: Vec<Entity>,
    gravity: f32,
    speed: f32,
    jump: f32,
    score: u32,
    won: bool,
}
impl Entity {
    fn overlap(self, b: Entity) -> bool {
        (0..3).all(|i| (self.p[i] - b.p[i]).abs() < self.size[i] + b.size[i] - 0.00001)
    }
}
impl World {
    fn add(&mut self, role: u8, p: [f32; 3], size: [f32; 3]) {
        self.list.push(Entity {
            p,
            home: p,
            size,
            role,
            alive: true,
            ..Default::default()
        });
    }
    fn step(&mut self, dx: f32, dz: f32, jump: bool) -> u32 {
        if self.won {
            return 0;
        }
        let mut events = 0;
        for i in 0..self.list.len() {
            let mut a = self.list[i];
            if a.role != PLAYER && a.role != BODY {
                continue;
            }
            if a.role == PLAYER {
                let mag = (dx * dx + dz * dz).sqrt().max(1.);
                for (axis, dir) in [(0, dx), (2, dz)] {
                    a.vel[axis] += (self.speed * dir / mag - a.vel[axis]) * 0.32;
                }
                if jump && a.coyote > 0 {
                    a.vel[1] = self.jump;
                    a.coyote = 0;
                    events |= 1
                }
            }
            a.coyote = a.coyote.saturating_sub(1);
            a.vel[1] = (a.vel[1] - self.gravity * DT).max(-32.);
            // Substeps prevent thin platforms being skipped by a falling body.
            let steps = (a.vel.iter().fold(0.0f32, |m, v| m.max(v.abs())) * DT / 0.08)
                .ceil()
                .max(1.) as usize;
            for _ in 0..steps {
                for k in [0, 2, 1] {
                    if a.vel[k].abs() < 0.000001 {
                        continue;
                    }
                    let old = a.p[k];
                    a.p[k] += a.vel[k] * DT / steps as f32;
                    for (j, &b) in self.list.iter().enumerate() {
                        if i == j || !(b.role == WALL || b.role == BODY) || !a.overlap(b) {
                            continue;
                        }
                        let d = a.size[k] + b.size[k];
                        if (old - b.p[k]).abs() < d - 0.001 {
                            continue;
                        }
                        if k == 1 && a.vel[k] < 0. {
                            a.coyote = 6
                        }
                        a.p[k] = b.p[k] - a.vel[k].signum() * d;
                        a.vel[k] = 0.;
                        break;
                    }
                }
            }
            let mut fallen = a.p[1] < -18.;
            let mut goal = false;
            if a.role == PLAYER {
                for b in &mut self.list {
                    if !b.alive || !a.overlap(*b) {
                        continue;
                    }
                    match b.role {
                        PICKUP => {
                            b.alive = false;
                            self.score += 1;
                            events |= 2
                        }
                        DANGER => fallen = true,
                        GOAL => goal = true,
                        _ => (),
                    }
                }
                if goal && !fallen && !self.list.iter().any(|b| b.role == PICKUP && b.alive) {
                    self.won = true;
                    events |= 8
                }
            }
            if fallen {
                a.p = a.home;
                a.vel = [0.; 3];
                a.coyote = 0;
                if a.role == PLAYER {
                    events |= 4
                }
            }
            self.list[i] = a;
        }
        events
    }
}
thread_local! {static GAME:RefCell<World>=RefCell::new(World::default());}
#[no_mangle]
pub extern "C" fn lyra_reset(gravity: f32, speed: f32, jump: f32) {
    GAME.with(|w| {
        *w.borrow_mut() = World {
            gravity,
            speed,
            jump,
            ..Default::default()
        }
    })
}
#[no_mangle]
pub extern "C" fn lyra_spawn(role: u8, x: f32, y: f32, z: f32, a: f32, b: f32, c: f32) {
    GAME.with(|w| w.borrow_mut().add(role, [x, y, z], [a, b, c]))
}
#[no_mangle]
pub extern "C" fn lyra_tick(x: f32, z: f32, jump: u32) -> u32 {
    GAME.with(|w| w.borrow_mut().step(x, z, jump != 0))
}
#[no_mangle]
pub extern "C" fn lyra_read(i: usize, k: usize) -> f32 {
    GAME.with(|w| {
        let w = w.borrow();
        let a = w.list[i];
        match k {
            0..=2 => a.p[k],
            3 => a.alive as u8 as f32,
            4 => w.score as f32,
            _ => a.coyote as f32,
        }
    })
}
#[cfg(test)]
mod tests {
    use super::*;
    fn level() -> World {
        let mut w = World {
            gravity: 22.,
            speed: 5.,
            jump: 8.,
            ..Default::default()
        };
        w.add(PLAYER, [0., 2., 0.], [0.35, 0.65, 0.35]);
        w.add(WALL, [0., -0.25, 0.], [5., 0.25, 3.]);
        w
    }
    #[test]
    fn land_jump_and_block() {
        let mut w = level();
        w.add(WALL, [3., 1., 0.], [0.5, 1., 2.]);
        for _ in 0..60 {
            w.step(0., 0., false);
        }
        assert!((w.list[0].p[1] - 0.65).abs() < 0.001);
        assert_eq!(w.step(1., 0., true), 1);
        assert_eq!(w.step(1., 0., true), 0);
        for _ in 0..80 {
            w.step(1., 0., false);
        }
        assert!((w.list[0].p[0] - 2.15).abs() < 0.002);
    }
    #[test]
    fn collectibles_gate_goal() {
        let mut w = level();
        w.add(GOAL, [0., 1., 0.], [3., 2., 2.]);
        w.add(PICKUP, [2., 0.6, 0.], [0.3; 3]);
        for _ in 0..35 {
            w.step(0., 0., false);
        }
        assert!(!w.won);
        for _ in 0..50 {
            w.step(1., 0., false);
        }
        assert_eq!(w.score, 1);
        assert!(w.won);
    }
    #[test]
    fn respawn_and_gravity() {
        let mut w = level();
        w.add(BODY, [2., 3., 1.], [0.5; 3]);
        w.list[0].p[1] = -22.;
        assert_eq!(w.step(0., 0., false), 4);
        assert_eq!(w.list[0].p[1], 2.);
        for _ in 0..90 {
            w.step(0., 0., false);
        }
        assert!((w.list[2].p[1] - 0.5).abs() < 0.01);
    }
}
