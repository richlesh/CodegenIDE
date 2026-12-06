#![allow(dead_code)]
#![allow(unused_macros)]

use std::any::Any;
use std::error::Error;
use std::fmt::Display;
use std::fs::{File};
use std::collections::HashMap;
use std::io::{BufReader, Read, Seek, SeekFrom, Write, stdin, stdout};
use regex::Regex;

pub fn debug(b:bool, msg:String, file:&str, line:u32) {
    if b { println!("Debug: {}({}) {}", file, line, msg); }
}

// https://fettblog.eu/rust-enums-wrapping-errors/
#[derive(Debug)]
pub enum CustomError { 
    GenericError(String),
    RuntimeError(String),
    NumberFormatError(String),
    InvalidArgumentError(String),
    IOError(String)
}

impl Display for CustomError {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            CustomError::GenericError(msg) => 
                write!(f, "GenericError {}", msg),
            CustomError::RuntimeError(msg) => 
                write!(f, "RuntimeError {}", msg),
            CustomError::NumberFormatError(msg) => 
                write!(f, "NumberFormatError {}", msg),
            CustomError::InvalidArgumentError(msg) => 
                write!(f, "InvalidArgumentError {}", msg),
            CustomError::IOError(msg) => 
                write!(f, "IOError {}", msg),
        }
    }
}

impl Error for CustomError {}

impl From<std::io::Error> for CustomError {
    fn from(err: std::io::Error) -> Self {
        CustomError::IOError(err.to_string())
    }
}

impl From<std::num::ParseIntError> for CustomError {
    fn from(err: std::num::ParseIntError) -> Self {
        CustomError::NumberFormatError(err.to_string())
    }
}

impl From<std::num::ParseFloatError> for CustomError {
    fn from(err: std::num::ParseFloatError) -> Self {
        CustomError::NumberFormatError(err.to_string())
    }
}

pub fn variant_eq<T>(a: &T, b: &T) -> bool {
    std::mem::discriminant(a) == std::mem::discriminant(b)
}

pub fn log_mod() {
    println!("utils is imported and ready to go");
}

pub fn program_name() -> Option<String> {
    std::env::current_exe()
        .ok()?
        .file_name()?
        .to_str()?
        .to_owned()
        .into()
}

macro_rules! tuple_to_string2 {
    ($tuple:expr) => {
        {
            let s = format!("{:?}", $tuple);
            let len = s.len() - 1;
            "<".to_string() + &s[1..len] + ">"
        }
    };
}

pub trait TupleLen { fn len(&self) -> usize; } 
impl<T1> TupleLen for (T1,) { fn len(&self) -> usize { 1 } } 
impl<T1,T2> TupleLen for (T1,T2) { fn len(&self) -> usize { 2 } } 
impl<T1,T2,T3> TupleLen for (T1,T2,T3) { fn len(&self) -> usize { 3 } } 

pub trait ElementFormatter { fn format(&self) -> String; }

impl ElementFormatter for dyn Any {
    fn format(&self) -> String {
        format!("{:?}", self)
    }
}

impl ElementFormatter for bool {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for char {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for i8 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for i16 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for isize {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for i32 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for i64 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for u8 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for u16 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for usize {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for u32 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for u64 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for f64 {
    fn format(&self) -> String {
        format!("{}", self)
    }
}

impl ElementFormatter for &str {
    fn format(&self) -> String {
        format!("\"{}\"", self)
    }
}

impl ElementFormatter for String {
    fn format(&self) -> String {
        format!("\"{}\"", self)
    }
}

impl<T: ElementFormatter> ElementFormatter for Vec<T> {
    fn format(&self) -> String {
        let mut result = String::new();
        for value in self {
            let s = value.format();
            result.push_str(s.as_str());
            result.push_str(", ");
        }
        if !result.is_empty() {
            result.pop(); // remove trailing comma and space
            result.pop();
        }
        format!("[{0}]", result)
    }
}

impl<T: ElementFormatter, U: ElementFormatter> ElementFormatter for HashMap<T, U> {
    fn format(&self) -> String {
        let mut result = String::new();
        for (key, value) in self.iter() {
            result.push_str(&format!("{} => {}, ", 
                key.format(), 
                value.format()));
        }
        if !result.is_empty() {
            result.pop(); // remove trailing comma and space
            result.pop();
        }
        format!("{{{0}}}", result)
    }
}

impl<T1: ElementFormatter> ElementFormatter for (T1,) { 
    fn format(&self) -> String {
        let v0:String = self.0.format();
        "<".to_string() + &v0 + ">"
    } 
}

impl<T1: ElementFormatter, T2: ElementFormatter> ElementFormatter for (T1,T2) {
    fn format(&self) -> String { 
        let v0:String = self.0.format();
        let v1:String = self.1.format();
        "<".to_string() + &v0 + ", " + &v1 + ">"
    }
} 

impl<T1: ElementFormatter, T2: ElementFormatter, T3: ElementFormatter> ElementFormatter for (T1,T2,T3) {
    fn format(&self) -> String { 
        let v0:String = self.0.format();
        let v1:String = self.1.format();
        let v2:String = self.2.format();
        "<".to_string() + &v0 + ", " + &v1 + ", " + &v2 + ">"
    }
} 

impl<T1: ElementFormatter, T2: ElementFormatter, T3: ElementFormatter, T4: ElementFormatter> ElementFormatter for (T1,T2,T3,T4) {
    fn format(&self) -> String { 
        let v0:String = self.0.format();
        let v1:String = self.1.format();
        let v2:String = self.2.format();
        let v3:String = self.3.format();
        "<".to_string() + &v0 + ", " + &v1 + ", " + &v2 + ", " + &v3 + ">"
    }
} 

impl<T1: ElementFormatter, T2: ElementFormatter, T3: ElementFormatter, T4: ElementFormatter, T5: ElementFormatter> ElementFormatter for (T1,T2,T3,T4,T5) {
    fn format(&self) -> String { 
        let v0:String = self.0.format();
        let v1:String = self.1.format();
        let v2:String = self.2.format();
        let v3:String = self.3.format();
        let v4:String = self.4.format();
        "<".to_string() + &v0 + ", " + &v1 + ", " + &v2 + ", " + &v3 + ", " + &v4 + ">"
    }
} 

impl<T1: ElementFormatter, T2: ElementFormatter, T3: ElementFormatter, T4: ElementFormatter, T5: ElementFormatter, T6: ElementFormatter> ElementFormatter for (T1,T2,T3,T4,T5,T6) {
    fn format(&self) -> String { 
        let v0:String = self.0.format();
        let v1:String = self.1.format();
        let v2:String = self.2.format();
        let v3:String = self.3.format();
        let v4:String = self.4.format();
        let v5:String = self.5.format();
        "<".to_string() + &v0 + ", " + &v1 + ", " + &v2 + ", " + &v3 + ", " + &v4 + ", " + &v5 + ">"
    }
} 

macro_rules! list_to_string {
    ($list:expr) => {
        {
            use $crate::utils::ElementFormatter;
            $list.format()
        }
    };
}

macro_rules! map_to_string {
    ($map:expr) => {
        {
            use $crate::utils::ElementFormatter;
            $map.format()
        }
    };
}

macro_rules! tuple_to_string {
    ($tuple:expr) => {
        {
            use $crate::utils::ElementFormatter;
            $tuple.format()
        }
    };
}

// Allows enums to have a string context
macro_rules! enum_str {
    (enum $name:ident {
        $($variant:ident = $val:expr),*,
    }) => {
        #[derive(Debug, Eq, PartialEq, IntoPrimitive, TryFromPrimitive, Copy, Clone)]
        #[repr(isize)]
        enum $name {
            $($variant = $val),*
        }

        impl $name {
            fn name(&self) -> &'static str {
                match self {
                    $($name::$variant => stringify!($variant)),*
                }
            }
        }
        impl utils::ElementFormatter for $name {
            fn format(&self) -> String {
                format!("{}", self.name())
            }
        }
    };
    // Same, but each variant carries the name it had in the Codegen source
    (enum $name:ident {
        $($variant:ident = $val:expr => $text:expr),*,
    }) => {
        #[derive(Debug, Eq, PartialEq, IntoPrimitive, TryFromPrimitive, Copy, Clone)]
        #[repr(isize)]
        enum $name {
            $($variant = $val),*
        }

        impl $name {
            fn name(&self) -> &'static str {
                match self {
                    $($name::$variant => $text),*
                }
            }
        }
        impl utils::ElementFormatter for $name {
            fn format(&self) -> String {
                format!("{}", self.name())
            }
        }
    };
}

pub fn regex_search(pattern: Regex, text: &str) -> bool {
    if let Some(_matched) = pattern.find(text) {
        return true;
    } else {
        return false;
    }
}

pub fn regex_find_first(pattern: Regex, text: &str) -> Vec<String> {
    let mut result = Vec::new();
    if let Some(captures) = pattern.captures(text) {
        for i in 0..captures.len() {
            if let Some(capture) = captures.get(i) {
                result.push(capture.as_str().to_string());
            }
        }
    }
    return result;
}

pub fn regex_find_all(pattern: Regex, text: &str) -> Vec<String> {
    let mut result = Vec::new();
    for captures in pattern.captures_iter(text) {
        for i in 0..captures.len() {
            if let Some(capture) = captures.get(i) {
                result.push(capture.as_str().to_string());
            }
        }
    }
    return result;
}

pub fn regex_replace_first(pattern: Regex, text: &str, replace_with: &str) -> String {
    pattern.replace(text, replace_with).to_string()
}

pub fn regex_replace_all(pattern: Regex, text: &str, replace_with: &str) -> String {
    pattern.replace_all(text, replace_with).to_string()
}

pub fn regex_split(pattern: Regex, text: &str) -> Vec<String> {
    pattern.split(text).map(|s| s.to_string()).collect()
}

pub fn file_size(fh: &mut File) -> i64 {
    let cur_pos = fh.stream_position();
    let file_size = fh.seek(SeekFrom::End(0)).expect("Can't seek to end of file");
    fh.seek(SeekFrom::Start(cur_pos.unwrap())).expect("Can't seek to last position of file");
    file_size as i64
}

pub fn get_byte<R: Read>(fh: &mut R) -> Option<u8> {
    let mut buffer = [0u8; 1];     // Allocate a buffer for a single byte

    match fh.read(&mut buffer) {
        Ok(0) => None,             // End of file
        Ok(_) => Some(buffer[0]),
        Err(_) => None,            // Handle errors by returning None
    }
}

pub fn get_codepoint<R: Read>(fh: &mut R) -> Option<u32> {
    let mut buffer = [0u8; 1];    // Buffer for reading one byte at a time

    while let Ok(bytes_read) = fh.read(&mut buffer) {
        if bytes_read == 0 {
            return None
        }

        let first_byte = buffer[0];

        // Determine the number of bytes in this UTF-8 sequence
        let mut codepoint:u32;
        let remaining_bytes = if first_byte & 0b1000_0000 == 0 {
            // 1-byte sequence (ASCII)
            codepoint = first_byte as u32;
            0
        } else if first_byte & 0b1110_0000 == 0b1100_0000 {
            // 2-byte sequence
            codepoint = (first_byte & 0b0001_1111) as u32;
            1
        } else if first_byte & 0b1111_0000 == 0b1110_0000 {
            // 3-byte sequence
            codepoint = (first_byte & 0b0000_1111) as u32;
            2
        } else if first_byte & 0b1111_1000 == 0b1111_0000 {
            // 4-byte sequence
            codepoint = (first_byte & 0b0000_0111) as u32;
            3
        } else {
            // Invalid UTF-8 start byte
            eprintln!("Error: Invalid UTF-8 start byte: 0x{:02X}", first_byte);
            continue;
        };

        // Read the continuation bytes
        for _ in 0..remaining_bytes {
            let bytes_read = fh.read(&mut buffer).unwrap_or(0);
            if bytes_read == 0 {
                eprintln!("Error: Unexpected EOF in the middle of a UTF-8 sequence");
                return None;
            }

            let continuation_byte = buffer[0];
            if continuation_byte & 0b1100_0000 != 0b1000_0000 {
                // Invalid continuation byte
                eprintln!("Error: Invalid UTF-8 continuation byte: 0x{:02X}", continuation_byte);
                return None;
            }

            codepoint = (codepoint << 6) | (continuation_byte & 0b0011_1111) as u32;
        }

        // Validate the codepoint
        if codepoint > 0x10FFFF || (codepoint >= 0xD800 && codepoint <= 0xDFFF) {
            eprintln!("Error: Invalid Unicode codepoint: U+{:X}", codepoint);
            return None;
        }

        return Some(codepoint);
    }

    return None;
}

pub fn put_codepoint<W: Write>(writer: &mut W, codepoint: u32) {
    // Convert the codepoint to a char, ensuring it's valid
    if let Some(character) = char::from_u32(codepoint) {
        // Convert the char to UTF-8 bytes and write it
        let _ = writer.write_all(character.to_string().as_bytes());
    } else {
        eprintln!("Invalid Unicode codepoint: U+{:X}", codepoint);
    }
}

pub fn prompt(message: &str) -> String {
    print!("{}", message);         // Print the prompt message
    stdout().flush().unwrap(); // Flush to ensure the message appears immediately
    
    let mut input = String::new();
    stdin()
        .read_line(&mut input)
        .expect("Failed to read line");
    
    input.trim().to_string()       // Trim whitespace and return the input
}

pub fn find_char(s: &str, c: char) -> i64 {
    for (i, ch) in s.chars().enumerate() {
        if ch == c {
            return i as i64;
        }
    }
    -1
}

pub fn rfind_char(s: &str, c: char) -> i64 {
    let s_chars: Vec<char> = s.chars().collect();
    let mut i = s_chars.len();
    while i > 0 {
        i -= 1;
        if s_chars[i] == c {
            return i as i64;
        }
    }
    -1
}

pub fn find_str(s: &str, needle: &str) -> i64 {
    if needle.is_empty() {
        return 0;
    }
    let needle_chars: Vec<char> = needle.chars().collect();
    let needle_len = needle_chars.len();
    let s_chars: Vec<char> = s.chars().collect();
    if needle_len > s_chars.len() {
        return -1;
    }
    for i in 0..=(s_chars.len() - needle_len) {
        if s_chars[i..(i + needle_len)] == needle_chars[..] {
            return i as i64;
        }
    }
    -1
}

pub fn rfind_str(s: &str, needle: &str) -> i64 {
    if needle.is_empty() {
        return s.chars().count() as i64;
    }
    let needle_chars: Vec<char> = needle.chars().collect();
    let needle_len = needle_chars.len();
    let s_chars: Vec<char> = s.chars().collect();
    if needle_len > s_chars.len() {
        return -1;
    }
    let mut i = s_chars.len() - needle_len;
    loop {
        if s_chars[i..(i + needle_len)] == needle_chars[..] {
            return i as i64;
        }
        if i == 0 {
            break;
        }
        i -= 1;
    }
    -1
}

pub fn buildHeader(header: &str) -> String {
    return buildHeader3(header, "*", 79);
}

pub fn buildHeader2(header: &str, c: &str) -> String {
    return buildHeader3(header, c, 79);
}

pub fn buildHeader3(header: &str, c: &str, width: usize) -> String{
    let separator:String = c.repeat(width);
    return String::from("\n") + &separator + "\n" + header + "\n" + &separator + "\n";
}

const DIGITS: &[u8; 36] = b"0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

pub fn toBase(value: i64, base: usize) -> String {
    if base < 2 || base > 36 {
        return "BaseError".to_string();
    }
    if value == 0 {
        return "0".to_string();
    }
    let neg = value < 0;
    let mut x = if neg { -(value as i128) } else { value as i128 };
    let b = base as i128;
    let mut result = String::new();
    while x > 0 {
        let d = (x % b) as usize;
        result.insert(0, DIGITS[d] as char);
        x /= b;
    }
    if neg {
        result.insert(0, '-');
    }
    result
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum PadAlignType {
    LEFT = 0,
    CENTER = 1,
    RIGHT = 2,
}

pub fn padAlign(s: &str, width: usize, align: PadAlignType, pad_with: &str, prefix: Option<&str>, prefix_front: Option<&str>) -> String {
    let mut result = match prefix {
        Some(p) => format!("{}{}", p, s),
        None => s.to_string(),
    };
    let prefix_front_len = prefix_front.map(|pf| pf.chars().count()).unwrap_or(0);
    let result_len = result.chars().count();
    let available = if width > result_len + prefix_front_len {
        width - result_len - prefix_front_len
    } else {
        0
    };
    if available > 0 {
        let pad: String = std::iter::repeat(pad_with).take(available).collect();
        match align {
            PadAlignType::RIGHT => {
                result = format!("{}{}", pad, result);
            }
            PadAlignType::CENTER => {
                let left = available / 2;
                let right = (available + 1) / 2;
                let lpad: String = std::iter::repeat(pad_with).take(left).collect();
                let rpad: String = std::iter::repeat(pad_with).take(right).collect();
                result = format!("{}{}{}", lpad, result, rpad);
            }
            PadAlignType::LEFT => {
                result = format!("{}{}", result, pad);
            }
        }
    }
    match prefix_front {
        Some(pf) => format!("{}{}", pf, result),
        None => result,
    }
}
/// A parsed format specification such as ">10.2f" or "06x":
/// [[fill]align][sign][0][width][.precision][type]
struct FormatSpec {
    fill: char,
    align: Option<char>,
    plus: bool,
    zero: bool,
    width: usize,
    precision: Option<usize>,
    kind: char,
}

fn parse_format_spec(spec: &str) -> FormatSpec {
    let chars: Vec<char> = spec.chars().collect();
    let mut i = 0;
    let mut result = FormatSpec { fill: ' ', align: None, plus: false, zero: false, width: 0, precision: None, kind: ' ' };
    let is_align = |c: char| c == '<' || c == '>' || c == '^';
    if chars.len() >= 2 && is_align(chars[1]) {
        result.fill = chars[0];
        result.align = Some(chars[1]);
        i = 2;
    } else if !chars.is_empty() && is_align(chars[0]) {
        result.align = Some(chars[0]);
        i = 1;
    }
    if i < chars.len() && chars[i] == '+' { result.plus = true; i += 1; }
    if i < chars.len() && chars[i] == '0' { result.zero = true; i += 1; }
    let start = i;
    while i < chars.len() && chars[i].is_ascii_digit() { i += 1; }
    result.width = chars[start..i].iter().collect::<String>().parse().unwrap_or(0);
    if i < chars.len() && chars[i] == '.' {
        i += 1;
        let start = i;
        while i < chars.len() && chars[i].is_ascii_digit() { i += 1; }
        result.precision = chars[start..i].iter().collect::<String>().parse().ok();
    }
    if i < chars.len() { result.kind = chars[i]; }
    result
}

/// Pads a formatted value to the spec's width. Numbers align right by default, other values left.
fn pad_formatted(s: String, spec: &FormatSpec, numeric: bool) -> String {
    let len = s.chars().count();
    if len >= spec.width { return s; }
    let n = spec.width - len;
    if spec.zero && spec.align.is_none() && numeric {
        let (sign, digits) = if s.starts_with('-') || s.starts_with('+') { s.split_at(1) } else { ("", s.as_str()) };
        return format!("{}{}{}", sign, "0".repeat(n), digits);
    }
    let fill = spec.fill.to_string();
    match spec.align.unwrap_or(if numeric { '>' } else { '<' }) {
        '<' => format!("{}{}", s, fill.repeat(n)),
        '^' => format!("{}{}{}", fill.repeat(n / 2), s, fill.repeat(n - n / 2)),
        _ => format!("{}{}", fill.repeat(n), s),
    }
}

/// Formats a float in exponent form like C and Python: 1.50e+02
fn format_exponent(value: f64, precision: usize, upper: bool) -> String {
    let s = format!("{:.*e}", precision, value);
    let (mantissa, exp) = s.split_once('e').unwrap_or((&s, "0"));
    let exp: i32 = exp.parse().unwrap_or(0);
    let result = format!("{}e{}{:02}", mantissa, if exp < 0 { '-' } else { '+' }, exp.abs());
    if upper { result.to_uppercase() } else { result }
}

/// Formats a float with the general (g) format: precision significant digits, exponent form
/// for very large or small values, trailing zeros removed.
fn format_general(value: f64, precision: usize, upper: bool) -> String {
    let p = if precision == 0 { 1 } else { precision };
    if value == 0.0 { return "0".to_string(); }
    if !value.is_finite() { return value.to_string(); }
    let exp = value.abs().log10().floor() as i32;
    let strip = |s: String| if s.contains('.') { s.trim_end_matches('0').trim_end_matches('.').to_string() } else { s };
    if exp < -4 || exp >= p as i32 {
        let s = format_exponent(value, p - 1, upper);
        let (mantissa, rest) = s.split_at(s.find(if upper { 'E' } else { 'e' }).unwrap_or(s.len()));
        format!("{}{}", strip(mantissa.to_string()), rest)
    } else {
        strip(format!("{:.*}", (p as i32 - 1 - exp).max(0) as usize, value))
    }
}

fn format_float(value: f64, spec: &FormatSpec) -> String {
    let mut s = match spec.kind {
        'f' | 'F' => format!("{:.*}", spec.precision.unwrap_or(6), value),
        'e' | 'E' => format_exponent(value, spec.precision.unwrap_or(6), spec.kind == 'E'),
        'g' | 'G' => format_general(value, spec.precision.unwrap_or(6), spec.kind == 'G'),
        _ => match spec.precision { Some(p) => format!("{:.*}", p, value), None => value.to_string() },
    };
    if spec.plus && value >= 0.0 { s.insert(0, '+'); }
    pad_formatted(s, spec, true)
}

/// A value that format_runtime() can format with a Codegen format specification.
pub trait FormatArg {
    fn format_with(&self, spec: &str) -> String;
}

macro_rules! impl_format_arg_int {
    ($($t:ty),*) => {$(
        impl FormatArg for $t {
            fn format_with(&self, spec: &str) -> String {
                let spec = parse_format_spec(spec);
                let mut s = match spec.kind {
                    'x' => format!("{:x}", self),
                    'X' => format!("{:X}", self),
                    'o' => format!("{:o}", self),
                    'b' => format!("{:b}", self),
                    'c' => return pad_formatted(char::from_u32(*self as u32).unwrap_or('?').to_string(), &spec, false),
                    'f' | 'F' | 'e' | 'E' | 'g' | 'G' => return format_float(*self as f64, &spec),
                    _ => self.to_string(),
                };
                if spec.plus && !s.starts_with('-') { s.insert(0, '+'); }
                pad_formatted(s, &spec, true)
            }
        }
    )*};
}
impl_format_arg_int!(i8, i16, i32, i64, isize, u8, u16, u32, u64, usize);

impl FormatArg for f64 {
    fn format_with(&self, spec: &str) -> String { format_float(*self, &parse_format_spec(spec)) }
}

impl FormatArg for f32 {
    fn format_with(&self, spec: &str) -> String { format_float(*self as f64, &parse_format_spec(spec)) }
}

impl FormatArg for str {
    fn format_with(&self, spec: &str) -> String {
        let spec = parse_format_spec(spec);
        let s: String = match spec.precision { Some(p) => self.chars().take(p).collect(), None => self.to_string() };
        pad_formatted(s, &spec, false)
    }
}

impl FormatArg for String {
    fn format_with(&self, spec: &str) -> String { self.as_str().format_with(spec) }
}

impl FormatArg for &str {
    fn format_with(&self, spec: &str) -> String { (*self).format_with(spec) }
}

impl FormatArg for char {
    fn format_with(&self, spec: &str) -> String { self.to_string().format_with(spec) }
}

impl FormatArg for bool {
    fn format_with(&self, spec: &str) -> String { self.to_string().format_with(spec) }
}

/// Formats values with a format string known only at run time, for example one chosen by the
/// program or read from a file. Rust's format! needs the format string when it compiles.
/// The format uses the same placeholders as Codegen's format(): {0}, {1:5d}, {2:.2f}, {0:<10s},
/// with {{ and }} for literal braces.
pub fn format_runtime(fmt: &str, args: &[&dyn FormatArg]) -> String {
    let mut result = String::new();
    let mut chars = fmt.chars().peekable();
    let mut next_index = 0;
    while let Some(c) = chars.next() {
        if c == '{' {
            if chars.peek() == Some(&'{') { chars.next(); result.push('{'); continue; }
            let mut field = String::new();
            while let Some(&d) = chars.peek() {
                chars.next();
                if d == '}' { break; }
                field.push(d);
            }
            let (index, spec) = field.split_once(':').unwrap_or((&field, ""));
            let index = if index.is_empty() { next_index } else { index.parse().unwrap_or(next_index) };
            next_index = index + 1;
            match args.get(index) {
                Some(arg) => result.push_str(&arg.format_with(spec)),
                None => { result.push('{'); result.push_str(&field); result.push('}'); }
            }
        } else if c == '}' {
            if chars.peek() == Some(&'}') { chars.next(); }
            result.push('}');
        } else {
            result.push(c);
        }
    }
    result
}

/// Converts a double to text the way Python, Java and Swift print it: 3.0, 0.1, 1e+308, 4.4e-05.
/// Rust's {} would print 3 and write out very large or small numbers in full.
pub fn double_to_string(value: f64) -> String {
    let s = format!("{:?}", value);
    match s.find('e') {
        Some(i) => {
            let (mantissa, exp) = s.split_at(i);
            let exp = &exp[1..];
            let (sign, digits) = match exp.strip_prefix('-') { Some(d) => ('-', d), None => ('+', exp) };
            format!("{}e{}{:0>2}", mantissa, sign, digits)
        }
        None => s,
    }
}

/// Reads one line, without its line ending, from standard input or a file.
/// Returns None at the end of the input, like getline() in the other languages.
pub fn get_line<R: std::io::BufRead>(reader: &mut R) -> Option<String> {
    let mut line = String::new();
    match reader.read_line(&mut line) {
        Ok(0) | Err(_) => None,
        Ok(_) => {
            if line.ends_with('\n') { line.pop(); }
            if line.ends_with('\r') { line.pop(); }
            Some(line)
        }
    }
}

/// Closes a file opened for reading. Returns a Result so it can be used with ?.
pub fn close_reader<R>(reader: R) -> std::io::Result<()> {
    drop(reader);
    Ok(())
}

/// Writes any buffered output and closes a file opened for writing.
pub fn close_writer<W: Write>(mut writer: W) -> std::io::Result<()> {
    writer.flush()
}

/// Milliseconds since 1970-01-01, for timing parts of a program.
pub fn clock_millis() -> isize {
    std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map(|d| d.as_millis() as isize).unwrap_or(0)
}

/// Converts text in the given base (2-16) to a number, or 0 if it isn't a number in that base.
#[allow(non_snake_case)]
pub fn fromBase(s: &str, base: isize) -> i64 {
    i64::from_str_radix(s.trim(), base as u32).unwrap_or(0)
}

/// Upper case of a code point, or the code point itself when it has no single upper case form.
pub fn to_upper_cp(cp: u32) -> u32 {
    char::from_u32(cp).and_then(|c| c.to_uppercase().next()).map_or(cp, |c| c as u32)
}

/// Lower case of a code point, or the code point itself when it has no single lower case form.
pub fn to_lower_cp(cp: u32) -> u32 {
    char::from_u32(cp).and_then(|c| c.to_lowercase().next()).map_or(cp, |c| c as u32)
}

/// Tests a code point with a char test such as |c| c.is_alphabetic(); false if it isn't a valid char.
pub fn cp_is<F: Fn(char) -> bool>(cp: u32, test: F) -> bool {
    char::from_u32(cp).map_or(false, test)
}

/// Formats values with a C printf-style format string such as "%5.2f", "%-10s" or "%g",
/// so sprintf() and printf() give the same output as in C, Java and Python.
pub fn c_format(fmt: &str, args: &[&dyn FormatArg]) -> String {
    let chars: Vec<char> = fmt.chars().collect();
    let mut result = String::new();
    let mut i = 0;
    let mut next = 0;
    while i < chars.len() {
        if chars[i] != '%' {
            result.push(chars[i]);
            i += 1;
            continue;
        }
        i += 1;
        if i < chars.len() && chars[i] == '%' {
            result.push('%');
            i += 1;
            continue;
        }
        let (mut left, mut plus, mut zero) = (false, false, false);
        while i < chars.len() && "-+ 0#".contains(chars[i]) {
            match chars[i] { '-' => left = true, '+' => plus = true, '0' => zero = true, _ => {} }
            i += 1;
        }
        // printf right-aligns everything, strings too, unless the - flag is given
        let mut spec = String::new();
        if left { spec.push('<'); } else if !zero { spec.push('>'); }
        if plus { spec.push('+'); }
        if zero && !left { spec.push('0'); }
        while i < chars.len() && (chars[i].is_ascii_digit() || chars[i] == '.') {
            spec.push(chars[i]);
            i += 1;
        }
        while i < chars.len() && "hlLqjzt".contains(chars[i]) { i += 1; }   // length modifiers
        if i < chars.len() {
            spec.push(match chars[i] { 'i' | 'u' => 'd', c => c });
            i += 1;
            if let Some(arg) = args.get(next) { result.push_str(&arg.format_with(&spec)); }
            next += 1;
        }
    }
    result
}
